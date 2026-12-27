@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.foundation.ExperimentalFoundationApi::class,
    androidx.compose.foundation.layout.ExperimentalLayoutApi::class
)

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
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.app.myapplication.R
import com.app.myapplication.data.RenewalItem
import com.app.myapplication.domain.DateUtils
import com.app.myapplication.domain.HomeAgenda
import com.app.myapplication.domain.HomeQuery
import com.app.myapplication.domain.HomeSort
import com.app.myapplication.domain.HomeStatusFilter
import com.app.myapplication.domain.MoneyUtils
import com.app.myapplication.domain.RenewalCategory
import com.app.myapplication.domain.ShareReport
import com.app.myapplication.domain.SpendCalculator
import com.app.myapplication.domain.TrialGuard
import com.app.myapplication.premium.FreePremiumManager
import com.app.myapplication.ui.AppViewModel
import com.app.myapplication.ui.components.AppFab
import com.app.myapplication.ui.components.CircleIconButton
import com.app.myapplication.ui.components.EmeraldPill
import com.app.myapplication.ui.components.IconMonogram
import com.app.myapplication.ui.components.InfoBanner
import com.app.myapplication.ui.components.MetalPassCard
import com.app.myapplication.ui.components.Ms
import com.app.myapplication.ui.components.ServiceMonogram
import com.app.myapplication.ui.components.SkeletonList
import com.app.myapplication.ui.components.SolidCrimsonPill
import com.app.myapplication.ui.components.Stitch
import com.app.myapplication.ui.components.StitchBody
import com.app.myapplication.ui.components.StitchButton
import com.app.myapplication.ui.components.StitchButtonKind
import com.app.myapplication.ui.components.StitchEmptyCard
import com.app.myapplication.ui.components.StitchMoney
import com.app.myapplication.ui.components.StitchPillChip
import com.app.myapplication.ui.components.StitchSheet
import com.app.myapplication.ui.components.StitchTitle
import com.app.myapplication.ui.components.SurfaceCard
import com.app.myapplication.ui.components.categoryLabel
import com.app.myapplication.ui.components.formatShortDate
import com.app.myapplication.ui.components.recurrenceLabel
import com.app.myapplication.ui.components.rowShape
import com.app.myapplication.ui.components.relativeLabel
import com.app.myapplication.ui.theme.RenewalTheme
import com.app.myapplication.ui.theme.StitchType
import java.time.LocalDate

// ---------------------------------------------------------------------------
// Stitch "Renewals" flagship Home: urgent metal pass deck, monthly spend card,
// triage pills, grouped squircle agenda rows and cancelled/saved archive row.
// Pure HomeContent(state, callbacks) + VM wrapper.
// ---------------------------------------------------------------------------

enum class HomeQuickView { ALL, TRIALS, OVERDUE }

enum class UrgentKind { OVERDUE, TRIAL, DUE_SOON, DRAFTS }

data class UrgentEntry(
    val kind: UrgentKind,
    val item: RenewalItem?,
    val days: Long
)

data class HomeSectionUi(
    val titleRes: Int,
    val items: List<RenewalItem>
)

data class HomeUiState(
    val itemsLoaded: Boolean,
    val isEmpty: Boolean,
    val totals: List<SpendCalculator.CurrencyTotals>,
    val selectedCurrency: String,
    val budgetMinor: Long,
    val urgentQueue: List<UrgentEntry>,
    val draftCount: Int,
    val permissionGranted: Boolean,
    val query: String,
    val searchResults: List<RenewalItem>,
    val quickView: HomeQuickView,
    val trialsCount: Int,
    val overdueCount: Int,
    val statusFilter: HomeStatusFilter,
    val categoryFilter: RenewalCategory?,
    val sort: HomeSort,
    val sections: List<HomeSectionUi>,
    val selectedIds: Set<Long>,
    val selectionMode: Boolean,
    val freeLimitReached: Boolean,
    val horizonMarks: List<Int>,
    val horizonUrgent: List<Int>,
    val cancelledCount: Int = 0,
    val cancelledMonthlyMinor: Long = 0L,
    val today: LocalDate = LocalDate.now()
) {
    val isLoading: Boolean get() = !itemsLoaded
    val hasUrgent: Boolean get() = urgentQueue.isNotEmpty() || draftCount > 0
    val hasActiveFilters: Boolean
        get() = statusFilter != HomeStatusFilter.ALL || categoryFilter != null || sort != HomeSort.DATE
    val activeFilterCount: Int
        get() = (if (statusFilter != HomeStatusFilter.ALL) 1 else 0) +
            (if (categoryFilter != null) 1 else 0) +
            (if (sort != HomeSort.DATE) 1 else 0)
    val selectedTotals: SpendCalculator.CurrencyTotals?
        get() = totals.firstOrNull { it.currencyCode == selectedCurrency } ?: totals.firstOrNull()
}

data class HomeCallbacks(
    val onAdd: () -> Unit = {},
    val onOpen: (Long) -> Unit = {},
    val onOpenDrafts: () -> Unit = {},
    val onMarkPaid: (RenewalItem) -> Unit = {},
    val onShare: () -> Unit = {},
    val onQueryChange: (String) -> Unit = {},
    val onQuickViewChange: (HomeQuickView) -> Unit = {},
    val onStatusChange: (HomeStatusFilter) -> Unit = {},
    val onCategoryChange: (RenewalCategory?) -> Unit = {},
    val onSortChange: (HomeSort) -> Unit = {},
    val onCurrencySelected: (String) -> Unit = {},
    val onClearFilters: () -> Unit = {},
    val onAllowNotifications: () -> Unit = {},
    val onOpenNotificationSettings: () -> Unit = {},
    val onToggleSelection: (Long) -> Unit = {},
    val onStartSelection: (Long) -> Unit = {},
    val onCancel: (RenewalItem) -> Unit = {},
    val onSnooze: (RenewalItem, Int) -> Unit = { _, _ -> },
    val onOpenCancelled: () -> Unit = {}
)

/** Pure derivation of every Home region from raw flows. Deterministic with an injected today. */
fun buildHomeUiState(
    items: List<RenewalItem>,
    itemsLoaded: Boolean,
    totals: List<SpendCalculator.CurrencyTotals>,
    budgetMinor: Long,
    draftCount: Int,
    permissionGranted: Boolean,
    query: String,
    quickView: HomeQuickView,
    status: HomeStatusFilter,
    category: RenewalCategory?,
    sort: HomeSort,
    selectedCurrency: String,
    selectedIds: Set<Long>,
    selectionMode: Boolean,
    today: LocalDate = LocalDate.now()
): HomeUiState {
    fun daysOf(item: RenewalItem): Long = DateUtils.daysUntil(item.nextRenewalDate, today)

    val resolvedCurrency = totals.firstOrNull { it.currencyCode == selectedCurrency }?.currencyCode
        ?: totals.firstOrNull()?.currencyCode
        ?: selectedCurrency.ifBlank { MoneyUtils.defaultCurrencyCode() }

    val trialWarnings = TrialGuard.trialsEndingSoon(items, withinDays = 7, today = today)
    val trialIds = trialWarnings.map { it.item.id }.toSet()
    val overdue = items.filter { it.isActive && daysOf(it) < 0 }
        .sortedWith(compareBy<RenewalItem> { daysOf(it) }.thenBy { it.name.lowercase() })
    val dueSoon = items.filter { it.isActive && it.id !in trialIds && daysOf(it) in 0..2 }
        .sortedWith(compareBy<RenewalItem> { daysOf(it) }.thenBy { it.name.lowercase() })
    val queue = mutableListOf<UrgentEntry>()
    overdue.forEach { queue += UrgentEntry(UrgentKind.OVERDUE, it, daysOf(it)) }
    trialWarnings.forEach { warning ->
        if (queue.none { it.item?.id == warning.item.id }) {
            queue += UrgentEntry(UrgentKind.TRIAL, warning.item, warning.daysLeft)
        }
    }
    dueSoon.forEach { queue += UrgentEntry(UrgentKind.DUE_SOON, it, daysOf(it)) }

    val baseQuery = HomeQuery(
        text = query,
        status = status,
        categories = category?.let { setOf(it) } ?: emptySet(),
        sort = sort
    )
    val filtered = HomeAgenda.apply(items, baseQuery)
    val quickFiltered = when (quickView) {
        HomeQuickView.ALL -> filtered
        HomeQuickView.TRIALS -> filtered.filter {
            it.isActive && it.category == RenewalCategory.TRIAL && daysOf(it) in 0..7
        }
        HomeQuickView.OVERDUE -> filtered.filter { it.isActive && daysOf(it) < 0 }
    }
    val sections: List<HomeSectionUi> = if (sort == HomeSort.DATE) {
        HomeAgenda.group(quickFiltered, today).map { group ->
            HomeSectionUi(titleRes = agendaTitleRes(group.section), items = group.items)
        }
    } else if (quickFiltered.isEmpty()) {
        emptyList()
    } else {
        listOf(HomeSectionUi(titleRes = R.string.upcoming_label, items = quickFiltered))
    }

    val searchResults = if (query.isBlank()) {
        items.filter { it.isActive }
            .sortedWith(compareBy<RenewalItem> { it.nextRenewalEpochDay }.thenBy { it.name.lowercase() })
            .take(8)
    } else {
        HomeAgenda.apply(items, HomeQuery(text = query, status = HomeStatusFilter.ALL, sort = HomeSort.DATE))
            .take(8)
    }

    val horizonItems = items.filter {
        it.isActive && it.currencyCode == resolvedCurrency && daysOf(it) in 0..30
    }
    val cancelledItems = items.filter { it.isCancelled }
    val cancelledMonthly = cancelledItems
        .filter { it.currencyCode == resolvedCurrency }
        .ifEmpty { cancelledItems }
        .sumOf { SpendCalculator.monthlyEquivalent(it.copy(isActive = true)) }
    return HomeUiState(
        itemsLoaded = itemsLoaded,
        isEmpty = itemsLoaded && items.isEmpty(),
        totals = totals,
        selectedCurrency = resolvedCurrency,
        budgetMinor = budgetMinor,
        urgentQueue = queue,
        draftCount = draftCount,
        permissionGranted = permissionGranted,
        query = query,
        searchResults = searchResults,
        quickView = quickView,
        trialsCount = trialWarnings.size,
        overdueCount = overdue.size,
        statusFilter = status,
        categoryFilter = category,
        sort = sort,
        sections = sections,
        selectedIds = selectedIds,
        selectionMode = selectionMode,
        freeLimitReached = items.count { it.isActive && !it.isCancelled } >= FreePremiumManager.FREE_ITEM_LIMIT,
        horizonMarks = horizonItems.map { daysOf(it).toInt() },
        horizonUrgent = horizonItems.filter { daysOf(it) <= 2 }.map { daysOf(it).toInt() },
        cancelledCount = cancelledItems.size,
        cancelledMonthlyMinor = cancelledMonthly,
        today = today
    )
}

private fun agendaTitleRes(section: com.app.myapplication.domain.AgendaSection): Int = when (section) {
    com.app.myapplication.domain.AgendaSection.OVERDUE -> R.string.agenda_overdue
    com.app.myapplication.domain.AgendaSection.TODAY -> R.string.agenda_today
    com.app.myapplication.domain.AgendaSection.NEXT_7_DAYS -> R.string.agenda_next7
    com.app.myapplication.domain.AgendaSection.NEXT_30_DAYS -> R.string.agenda_next30
    com.app.myapplication.domain.AgendaSection.LATER -> R.string.agenda_later
    com.app.myapplication.domain.AgendaSection.PAUSED -> R.string.agenda_paused
    com.app.myapplication.domain.AgendaSection.CANCELLED -> R.string.agenda_cancelled
}

@Composable
fun HomeScreen(
    vm: AppViewModel,
    onAdd: () -> Unit,
    onOpen: (Long) -> Unit,
    onOpenDrafts: () -> Unit,
    onOpenInsights: () -> Unit,
    bottomBar: @Composable () -> Unit = {},
    floatingActionButton: @Composable () -> Unit = {},
    snackbarHost: @Composable () -> Unit = {},
    onOpenCancelled: () -> Unit = {}
) {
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
    var quickViewName by rememberSaveable { mutableStateOf(HomeQuickView.ALL.name) }
    val quickView = runCatching { HomeQuickView.valueOf(quickViewName) }.getOrDefault(HomeQuickView.ALL)
    var selectedCurrencyName by rememberSaveable { mutableStateOf("") }
    var searchExpanded by rememberSaveable { mutableStateOf(false) }
    val bulk = rememberBulkSelectionState()
    val bulkSelectableIds = remember(items) { items.map { it.id }.toSet() }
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

    val state = remember(
        items, itemsLoaded, totals, draftCount, budgetMinor, currencyCode,
        queryText, statusFilter, categoryFilter, sort, quickView, selectedCurrencyName,
        bulk.selectedIds, bulk.active, notifGranted
    ) {
        buildHomeUiState(
            items = items,
            itemsLoaded = itemsLoaded,
            totals = totals,
            budgetMinor = budgetMinor,
            draftCount = draftCount,
            permissionGranted = notifGranted,
            query = queryText,
            quickView = quickView,
            status = statusFilter,
            category = categoryFilter,
            sort = sort,
            selectedCurrency = selectedCurrencyName.ifBlank { currencyCode },
            selectedIds = bulk.selectedIds,
            selectionMode = bulk.active
        )
    }

    val callbacks = HomeCallbacks(
        onAdd = onAdd,
        onOpen = onOpen,
        onOpenDrafts = onOpenDrafts,
        onMarkPaid = { vm.markPaid(it) },
        onShare = {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, shareSubject)
                putExtra(Intent.EXTRA_TEXT, ShareReport.build(items))
            }
            context.startActivity(Intent.createChooser(intent, shareChooserTitle))
        },
        onQueryChange = { queryText = it },
        onQuickViewChange = { quickViewName = it.name },
        onStatusChange = { statusName = it.name },
        onCategoryChange = { categoryName = it?.name ?: "" },
        onSortChange = { sortName = it.name },
        onCurrencySelected = { selectedCurrencyName = it },
        onClearFilters = {
            queryText = ""
            statusName = HomeStatusFilter.ALL.name
            categoryName = ""
            sortName = HomeSort.DATE.name
            quickViewName = HomeQuickView.ALL.name
        },
        onAllowNotifications = { launcher.launch(Manifest.permission.POST_NOTIFICATIONS) },
        onOpenNotificationSettings = {
            context.startActivity(
                Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.fromParts("package", context.packageName, null)
                )
            )
        },
        onToggleSelection = { bulk.toggle(it) },
        onStartSelection = { bulk.start(it) },
        onCancel = { vm.cancel(it) },
        onSnooze = { item, days -> vm.snooze(item, days) },
        onOpenCancelled = onOpenCancelled
    )

    Box(modifier = Modifier.fillMaxSize()) {
        HomeContent(
            state = state,
            callbacks = callbacks,
            searchExpanded = searchExpanded,
            onSearchExpandedChange = { searchExpanded = it },
            bottomBar = bottomBar,
            floatingActionButton = floatingActionButton,
            snackbarHost = snackbarHost
        )
        BulkSelectionBar(
            vm = vm,
            items = items,
            selectableIds = bulkSelectableIds,
            state = bulk,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun HomeContent(
    state: HomeUiState,
    callbacks: HomeCallbacks,
    searchExpanded: Boolean = false,
    onSearchExpandedChange: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier,
    bottomBar: @Composable () -> Unit = {},
    floatingActionButton: @Composable () -> Unit = {},
    snackbarHost: @Composable () -> Unit = {}
) {
    var showFilters by rememberSaveable { mutableStateOf(false) }
    var reviewEntry by remember { mutableStateOf<UrgentEntry?>(null) }

    Box(modifier = modifier.fillMaxSize().background(Stitch.canvas)) {
        Scaffold(
            modifier = Modifier.fillMaxSize().imePadding(),
            containerColor = Stitch.canvas,
            contentColor = Stitch.ink,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                HomeHeader(
                    state = state,
                    callbacks = callbacks,
                    searchExpanded = searchExpanded,
                    onSearchExpandedChange = onSearchExpandedChange
                )
            },
            bottomBar = bottomBar,
            floatingActionButton = {
                if (!state.isEmpty && !searchExpanded) floatingActionButton()
            },
            snackbarHost = snackbarHost
        ) { inner ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(inner)
            ) {
                LazyColumn(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .widthIn(max = 412.dp)
                        .fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 4.dp,
                        bottom = 112.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    if (state.isLoading) {
                        item(key = "loading", contentType = "skeleton") {
                            SkeletonList(count = 3, modifier = Modifier.padding(top = 12.dp))
                        }
                    }
                    if (state.itemsLoaded && !state.isEmpty) {
                        if (state.urgentQueue.isNotEmpty()) {
                            item(key = "pass-deck", contentType = "pass_deck") {
                                UrgentDeck(
                                    entries = state.urgentQueue.take(4),
                                    onAction = { reviewEntry = it }
                                )
                            }
                        }
                        if (state.totals.isNotEmpty()) {
                            item(key = "spend-summary", contentType = "spend_summary") {
                                SpendSummary(
                                    state = state,
                                    callbacks = callbacks
                                )
                            }
                        }
                        item(key = "triage", contentType = "triage") {
                            TriageBar(state = state, callbacks = callbacks, onOpenFilters = { showFilters = true })
                        }
                        if (state.hasActiveFilters) {
                            item(key = "active-filters", contentType = "active_filters") {
                                ActiveFilterSummary(state = state, callbacks = callbacks)
                            }
                        }
                        if (!state.permissionGranted) {
                            item(key = "permission", contentType = "permission") {
                                InfoBanner(
                                    text = stringResource(R.string.reminders_off_body),
                                    icon = Ms.Notifications,
                                    actionLabel = stringResource(R.string.settings_action),
                                    onAction = callbacks.onOpenNotificationSettings,
                                    stackActionBelow = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                    when {
                        state.isLoading -> Unit
                        state.isEmpty -> item(key = "empty", contentType = "empty") {
                            EmptyHome(onAdd = callbacks.onAdd)
                        }
                        state.sections.isEmpty() -> item(key = "no-match", contentType = "no_match") {
                            NoMatchHome(onClear = callbacks.onClearFilters)
                        }
                        else -> {
                            state.sections.forEachIndexed { sectionIndex, section ->
                                item(
                                    key = "section-" + section.titleRes + "-" + sectionIndex,
                                    contentType = "section"
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        AgendaSectionHeader(
                                            section = section,
                                            currencyCode = state.selectedCurrency
                                        )
                                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            section.items.forEachIndexed { index, item ->
                                                val shape = RenewalTheme.shapes.rowShape(index, section.items.size)
                                                AgendaRow(
                                                    item = item,
                                                    today = state.today,
                                                    shape = shape,
                                                    selected = item.id in state.selectedIds,
                                                    selectionMode = state.selectionMode,
                                                    onClick = {
                                                        if (state.selectionMode) callbacks.onToggleSelection(item.id)
                                                        else callbacks.onOpen(item.id)
                                                    },
                                                    onLongClick = { callbacks.onStartSelection(item.id) }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            if (!state.selectionMode) {
                                item(key = "cancelled-saved", contentType = "cancelled_saved") {
                                    CancelledSavedRow(
                                        cancelledCount = state.cancelledCount,
                                        monthlyMinor = state.cancelledMonthlyMinor,
                                        currencyCode = state.selectedCurrency,
                                        onClick = callbacks.onOpenCancelled
                                    )
                                }
                            }
                        }
                    }
                    if (state.freeLimitReached) {
                        item(key = "free-limit", contentType = "footnote") {
                            Text(
                                text = stringResource(
                                    R.string.free_limit_home,
                                    FreePremiumManager.FREE_ITEM_LIMIT
                                ),
                                style = StitchType.sans(12.sp, FontWeight.Medium, lineHeight = 17.sp),
                                color = Stitch.slate,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                    }
                }
                if (searchExpanded) {
                    SearchOverlay(
                        state = state,
                        callbacks = callbacks,
                        onClose = { onSearchExpandedChange(false) }
                    )
                }
            }
        }
    }

    if (showFilters) {
        FilterSheet(
            state = state,
            callbacks = callbacks,
            onDismiss = { showFilters = false }
        )
    }
    reviewEntry?.let { entry ->
        PassReviewSheet(
            entry = entry,
            callbacks = callbacks,
            onDismiss = { reviewEntry = null }
        )
    }
}

@Composable
private fun HomeHeader(
    state: HomeUiState,
    callbacks: HomeCallbacks,
    searchExpanded: Boolean,
    onSearchExpandedChange: (Boolean) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Stitch.canvas)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .align(Alignment.Center)
                .widthIn(max = 412.dp)
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            StitchTitle(text = stringResource(R.string.home_title), size = 23.sp, weight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CircleIconButton(
                    icon = if (searchExpanded) Ms.Close else Ms.Search,
                    contentDescription = stringResource(R.string.search_subscriptions_hint),
                    onClick = { onSearchExpandedChange(!searchExpanded) }
                )
                if (!state.isEmpty) {
                    CircleIconButton(
                        icon = Ms.IosShare,
                        contentDescription = stringResource(R.string.share_action),
                        onClick = callbacks.onShare
                    )
                }
            }
        }
    }
}

@Composable
private fun UrgentDeck(
    entries: List<UrgentEntry>,
    onAction: (UrgentEntry) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val cardWidth = (maxWidth - 20.dp).coerceAtMost(344.dp)
            val listState = rememberLazyListState()
            val activeDot = listState.firstVisibleItemIndex.coerceIn(0, (entries.size - 1).coerceAtLeast(0))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LazyRow(
                    state = listState,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(
                        items = entries,
                        key = { it.item?.id ?: it.hashCode() }
                    ) { entry ->
                        UrgentPassCard(
                            entry = entry,
                            modifier = Modifier.width(cardWidth),
                            onAction = { onAction(entry) }
                        )
                    }
                }
                if (entries.size > 1) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        entries.indices.forEach { index ->
                            val active = index == activeDot
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 3.dp)
                                    .size(width = if (active) 14.dp else 6.dp, height = 6.dp)
                                    .clip(CircleShape)
                                    .background(if (active) Stitch.ink else Stitch.ink.copy(alpha = 0.20f))
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UrgentPassCard(
    entry: UrgentEntry,
    modifier: Modifier = Modifier,
    onAction: () -> Unit
) {
    val item = entry.item ?: return
    val isTrial = entry.kind == UrgentKind.TRIAL
    val isOverdue = entry.kind == UrgentKind.OVERDUE
    val pill = when {
        isOverdue -> stringResource(R.string.agenda_overdue)
        isTrial -> stringResource(R.string.home_ends_in_days, entry.days.coerceAtLeast(0).toInt())
        entry.days == 0L -> stringResource(R.string.home_due_today)
        else -> stringResource(R.string.home_due_in_days, entry.days.toInt())
    }
    val metaRight = if (isTrial) {
        stringResource(
            R.string.meta_pair,
            stringResource(R.string.cat_trial),
            formatShortDate(item.nextRenewalEpochDay)
        )
    } else {
        stringResource(R.string.payment_due_on, formatShortDate(item.nextRenewalEpochDay))
    }
    val subLeft = stringResource(
        R.string.meta_pair,
        MoneyUtils.format(item.costMinor, item.currencyCode),
        if (isTrial) stringResource(R.string.home_auto_renew) else categoryLabel(item.category)
    )
    val actionLabel = if (isTrial) stringResource(R.string.home_review_action) else stringResource(R.string.mark_paid)
    val textMeasurer = rememberTextMeasurer()
    val subLeftStyle = StitchType.sans(13.sp, FontWeight.Normal, lineHeight = 18.sp, tabular = true)
    val actionStyle = StitchType.sans(12.5.sp, FontWeight.SemiBold, lineHeight = 16.sp)
    BoxWithConstraints(modifier = modifier) {
        val density = LocalDensity.current
        val innerWidthPx = constraints.maxWidth - with(density) { 36.dp.roundToPx() }
        val fixedRowPx = with(density) { (40.dp + 12.dp + 12.dp + 28.dp).roundToPx() }
        val actionTextPx = remember(actionLabel, actionStyle, density, textMeasurer) {
            textMeasurer.measure(actionLabel, actionStyle).size.width
        }
        val subLeftPx = remember(subLeft, subLeftStyle, density, textMeasurer) {
            textMeasurer.measure(subLeft, subLeftStyle).size.width
        }
        val stackActionBelow = subLeftPx > (innerWidthPx - fixedRowPx - actionTextPx - with(density) { 2.dp.roundToPx() }).coerceAtLeast(0)
        MetalPassCard(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SolidCrimsonPill(text = pill)
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    Text(
                        text = metaRight,
                        style = StitchType.sans(12.sp, FontWeight.Medium, lineHeight = 16.sp, tabular = true),
                        color = Stitch.white.copy(alpha = 0.72f),
                        textAlign = TextAlign.End,
                        maxLines = 2
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ServiceMonogram(name = item.name, size = 40.dp, onDarkSurface = true)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.name,
                        style = StitchType.display(
                            size = 14.5.sp,
                            weight = FontWeight.SemiBold,
                            lineHeight = 19.sp,
                            tracking = (-0.1).sp
                        ),
                        color = Stitch.white,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = subLeft,
                        style = subLeftStyle,
                        color = Stitch.white.copy(alpha = 0.72f),
                        maxLines = 2
                    )
                }
                if (!stackActionBelow) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Stitch.white)
                            .clickable(role = Role.Button, onClick = onAction)
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = actionLabel,
                            style = actionStyle,
                            color = Stitch.obsidianCore,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
            if (stackActionBelow) {
                Spacer(Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .align(Alignment.End)
                        .clip(CircleShape)
                        .background(Stitch.white)
                        .clickable(role = Role.Button, onClick = onAction)
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = actionLabel,
                        style = actionStyle,
                        color = Stitch.obsidianCore,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

@Composable
private fun SpendSummary(
    state: HomeUiState,
    callbacks: HomeCallbacks
) {
    val totals = state.selectedTotals ?: return
    val code = totals.currencyCode
    val formatted = MoneyUtils.format(totals.monthlyMinor, code)
    val dot = formatted.lastIndexOf('.')
    val whole = if (dot >= 0) formatted.substring(0, dot) else formatted
    val decimal = if (dot >= 0) formatted.substring(dot) else ""
    val yearly = stringResource(R.string.home_spend_yearly, MoneyUtils.format(totals.yearlyMinor, code))
    val next30 = stringResource(R.string.home_spend_next30, MoneyUtils.format(totals.next30DaysMinor, code))
    val meta = stringResource(R.string.meta_pair, yearly, next30)
    val budget = state.budgetMinor
    val percent = if (budget > 0L) ((totals.monthlyMinor * 100L) / budget).toInt().coerceIn(0, 100) else 0
    val monthlyFrac = if (budget > 0L) (totals.monthlyMinor.toFloat() / budget.toFloat()).coerceIn(0f, 1f) else 0f
    val currencyOptions = state.totals.map { it.currencyCode }.distinct()
        .ifEmpty { listOf(code) }

    SurfaceCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.monthly_spend_label),
                style = StitchType.sans(13.sp, FontWeight.Medium, lineHeight = 18.sp),
                color = Stitch.slate
            )
            if (currencyOptions.size > 1) {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Stitch.canvas)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    currencyOptions.forEach { option ->
                        val selected = option == code
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (selected) Stitch.card else Color.Transparent)
                                .clickable(role = Role.Button) { callbacks.onCurrencySelected(option) }
                                .padding(horizontal = 10.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = option,
                                style = StitchType.sans(
                                    size = 12.sp,
                                    weight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    lineHeight = 16.sp
                                ),
                                color = if (selected) Stitch.ink else Stitch.slate,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = whole,
                style = StitchType.display(
                    size = 35.sp,
                    weight = FontWeight.Bold,
                    lineHeight = 38.sp,
                    tracking = (-0.5).sp,
                    tabular = true
                ),
                color = Stitch.ink,
                maxLines = 1
            )
            if (decimal.isNotEmpty()) {
                Text(
                    text = decimal,
                    style = StitchType.display(
                        size = 24.sp,
                        weight = FontWeight.SemiBold,
                        lineHeight = 30.sp,
                        tracking = (-0.3).sp,
                        tabular = true
                    ),
                    color = Stitch.ink.copy(alpha = 0.72f),
                    maxLines = 1
                )
            }
            Spacer(Modifier.width(6.dp))
            Text(
                text = stringResource(R.string.home_spend_per_month),
                style = StitchType.sans(13.5.sp, FontWeight.Medium, lineHeight = 18.sp),
                color = Stitch.slate,
                modifier = Modifier.padding(bottom = 3.dp)
            )
        }
        Spacer(Modifier.height(8.dp))
        StitchBody(
            text = meta,
            size = 12.5.sp,
            color = Stitch.slate,
            tabular = true,
            maxLines = 2
        )
        if (budget > 0L) {
            Spacer(Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(Stitch.track)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(monthlyFrac)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(Stitch.emerald)
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(
                        R.string.home_budget_left,
                        MoneyUtils.format((budget - totals.monthlyMinor).coerceAtLeast(0L), code),
                        MoneyUtils.format(budget, code)
                    ),
                    style = StitchType.sans(12.5.sp, FontWeight.Normal, lineHeight = 17.sp, tabular = true),
                    color = Stitch.slate,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = stringResource(R.string.home_budget_percent, percent),
                    style = StitchType.sans(12.5.sp, FontWeight.SemiBold, lineHeight = 17.sp, tabular = true),
                    color = Stitch.ink,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun TriageBar(
    state: HomeUiState,
    callbacks: HomeCallbacks,
    onOpenFilters: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            StitchPillChip(
                label = stringResource(R.string.filter_all),
                selected = state.quickView == HomeQuickView.ALL,
                onClick = { callbacks.onQuickViewChange(HomeQuickView.ALL) }
            )
            StitchPillChip(
                label = stringResource(R.string.triage_trials_count, state.trialsCount),
                selected = state.quickView == HomeQuickView.TRIALS,
                onClick = { callbacks.onQuickViewChange(HomeQuickView.TRIALS) }
            )
            StitchPillChip(
                label = stringResource(R.string.triage_overdue_count, state.overdueCount),
                selected = state.quickView == HomeQuickView.OVERDUE,
                onClick = { callbacks.onQuickViewChange(HomeQuickView.OVERDUE) },
                dot = Stitch.crimson
            )
            StitchPillChip(
                label = stringResource(R.string.home_triage_drafts, state.draftCount),
                selected = false,
                onClick = callbacks.onOpenDrafts
            )
        }
        CircleIconButton(
            icon = Ms.Tune,
            contentDescription = stringResource(R.string.filters_title),
            onClick = onOpenFilters,
            size = 34.dp,
            iconSize = 18.dp
        )
    }
}

@Composable
private fun ActiveFilterSummary(
    state: HomeUiState,
    callbacks: HomeCallbacks
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (state.statusFilter != HomeStatusFilter.ALL) {
            StitchPillChip(
                label = statusFilterLabel(state.statusFilter),
                selected = true,
                onClick = { callbacks.onStatusChange(HomeStatusFilter.ALL) }
            )
        }
        state.categoryFilter?.let { category ->
            StitchPillChip(
                label = categoryLabel(category),
                selected = true,
                onClick = { callbacks.onCategoryChange(null) }
            )
        }
        if (state.sort != HomeSort.DATE) {
            StitchPillChip(
                label = sortLabel(state.sort),
                selected = true,
                onClick = { callbacks.onSortChange(HomeSort.DATE) }
            )
        }
        Text(
            text = stringResource(R.string.filter_clear_action),
            style = StitchType.sans(12.sp, FontWeight.SemiBold, lineHeight = 16.sp),
            color = Stitch.emeraldInk,
            modifier = Modifier
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = callbacks.onClearFilters)
                .padding(horizontal = 10.dp, vertical = 8.dp)
        )
    }
}

@Composable
private fun AgendaSectionHeader(
    section: HomeSectionUi,
    currencyCode: String
) {
    val total = section.items.sumOf { it.costMinor }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = stringResource(section.titleRes),
            style = StitchType.display(13.sp, FontWeight.SemiBold, lineHeight = 17.sp),
            color = Stitch.ink
        )
        if (section.items.isNotEmpty()) {
            Text(
                text = pluralStringResource(
                    R.plurals.home_bills_count,
                    section.items.size,
                    section.items.size,
                    MoneyUtils.format(total, section.items.first().currencyCode.ifBlank { currencyCode })
                ),
                style = StitchType.sans(12.5.sp, FontWeight.Normal, lineHeight = 17.sp, tabular = true),
                color = Stitch.slate
            )
        }
    }
}

@Composable
private fun AgendaRow(
    item: RenewalItem,
    today: LocalDate,
    shape: androidx.compose.ui.graphics.Shape,
    selected: Boolean,
    selectionMode: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val days = DateUtils.daysUntil(item.nextRenewalDate, today)
    val recurrence = recurrenceLabel(item.recurrence)
    val subtitle = stringResource(
        R.string.meta_pair,
        formatShortDate(item.nextRenewalEpochDay),
        recurrence
    )
    val statusText = when {
        days < 0 -> stringResource(R.string.agenda_overdue)
        item.category == RenewalCategory.TRIAL && days <= 2L ->
            stringResource(R.string.home_ends_in_days, days.toInt())
        days == 0L -> stringResource(R.string.home_auto_pay)
        days <= 7L -> relativeLabel(days)
        else -> stringResource(R.string.home_auto_pay)
    }
    val statusColor = when {
        days < 0 -> Stitch.crimsonInk
        item.category == RenewalCategory.TRIAL && days <= 2L -> Stitch.crimsonInk
        days in 0..7 -> Stitch.slate
        else -> Stitch.emeraldInk
    }
    val container = if (selected) Stitch.emeraldPill else Stitch.card
    val border = if (selected) Stitch.emerald else Stitch.hairline
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 68.dp)
            .clip(shape)
            .background(container)
            .border(1.dp, border, shape)
            .combinedClickable(
                role = Role.Button,
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (selectionMode) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(if (selected) Stitch.emeraldSolid else Stitch.track)
                    .border(1.dp, if (selected) Stitch.emeraldSolid else Stitch.hairline, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (selected) {
                    Icon(Ms.Check, contentDescription = null, tint = Stitch.onEmeraldSolid, modifier = Modifier.size(16.dp))
                }
            }
        }
        ServiceMonogram(name = item.name, size = 40.dp)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.name,
                style = StitchType.display(
                    size = 14.5.sp,
                    weight = FontWeight.SemiBold,
                    lineHeight = 19.sp,
                    tracking = (-0.1).sp
                ),
                color = Stitch.ink,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(3.dp))
            StitchBody(
                text = subtitle,
                size = 12.5.sp,
                color = Stitch.slate,
                tabular = true,
                maxLines = 1
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            StitchMoney(
                text = MoneyUtils.format(item.costMinor, item.currencyCode),
                size = 14.5.sp
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = statusText,
                style = StitchType.sans(11.5.sp, FontWeight.Medium, lineHeight = 15.sp, tabular = true),
                color = statusColor,
                textAlign = TextAlign.End,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun CancelledSavedRow(
    cancelledCount: Int,
    monthlyMinor: Long,
    currencyCode: String,
    onClick: () -> Unit
) {
    val summary = stringResource(
        R.string.home_cancelled_saved_summary,
        cancelledCount,
        MoneyUtils.format(monthlyMinor, currencyCode.ifBlank { MoneyUtils.defaultCurrencyCode() })
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RenewalTheme.shapes.shape)
            .background(Stitch.card)
            .border(1.dp, Stitch.hairline, RenewalTheme.shapes.shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        IconMonogram(
            icon = Ms.Savings,
            size = 40.dp,
            container = Stitch.emeraldPill,
            content = Stitch.emeraldInk
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.home_cancelled_saved_title),
                style = StitchType.sans(14.sp, FontWeight.SemiBold, lineHeight = 19.sp),
                color = Stitch.ink
            )
            Spacer(Modifier.height(3.dp))
            StitchBody(text = summary, size = 12.sp, tabular = true, maxLines = 2)
        }
        Icon(Ms.ChevronRight, contentDescription = null, tint = Stitch.slate, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun EmptyHome(onAdd: () -> Unit) {
    StitchEmptyCard(
        title = stringResource(R.string.empty_home_title),
        body = stringResource(R.string.empty_home_body),
        icon = Ms.Autorenew,
        actionLabel = stringResource(R.string.empty_home_action),
        onAction = onAdd,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp)
    )
}

@Composable
private fun NoMatchHome(onClear: () -> Unit) {
    StitchEmptyCard(
        title = stringResource(R.string.no_matching_items),
        body = stringResource(R.string.filter_clear_action),
        icon = Ms.Search,
        actionLabel = stringResource(R.string.filter_clear_action),
        onAction = onClear,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp)
    )
}

@Composable
private fun SearchOverlay(
    state: HomeUiState,
    callbacks: HomeCallbacks,
    onClose: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Stitch.canvas)
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(modifier = Modifier.weight(1f)) {
                com.app.myapplication.ui.components.StitchTextField(
                    value = state.query,
                    onValueChange = callbacks.onQueryChange,
                    label = stringResource(R.string.search_subscriptions_hint),
                    leadingIcon = Ms.Search,
                    trailingIcon = {
                        if (state.query.isNotEmpty()) {
                            CircleIconButton(
                                icon = Ms.Close,
                                contentDescription = stringResource(R.string.cancel_label),
                                onClick = { callbacks.onQueryChange("") },
                                size = 26.dp,
                                iconSize = 15.dp,
                                bordered = false,
                                container = Stitch.track
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            CircleIconButton(
                icon = Ms.Close,
                contentDescription = stringResource(R.string.cancel_label),
                onClick = onClose
            )
        }
        Spacer(Modifier.height(12.dp))
        if (state.searchResults.isEmpty()) {
            Text(
                text = stringResource(R.string.no_matching_items),
                style = StitchType.sans(13.sp, FontWeight.Medium, lineHeight = 18.sp),
                color = Stitch.slate,
                modifier = Modifier.padding(16.dp)
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(3.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(state.searchResults, key = { it.id }) { item ->
                    val index = state.searchResults.indexOf(item)
                    val shape = RenewalTheme.shapes.rowShape(index, state.searchResults.size)
                    AgendaRow(
                        item = item,
                        today = state.today,
                        shape = shape,
                        selected = false,
                        selectionMode = false,
                        onClick = {
                            onClose()
                            callbacks.onOpen(item.id)
                        },
                        onLongClick = {}
                    )
                }
            }
        }
    }
}

@Composable
private fun FilterSheet(
    state: HomeUiState,
    callbacks: HomeCallbacks,
    onDismiss: () -> Unit
) {
    val sorts = HomeSort.entries
    val statuses = HomeStatusFilter.entries
    val categories = RenewalCategory.entries
    StitchSheet(onDismiss = onDismiss) {
        StitchTitle(text = stringResource(R.string.filters_title), size = 18.sp)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 360.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            FilterSection(title = stringResource(R.string.filter_sort_label)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    sorts.forEach { sort ->
                        StitchPillChip(
                            label = sortLabel(sort),
                            selected = state.sort == sort,
                            onClick = { callbacks.onSortChange(sort) }
                        )
                    }
                }
            }
            FilterSection(title = stringResource(R.string.filter_status_label)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    statuses.forEach { status ->
                        StitchPillChip(
                            label = statusFilterLabel(status),
                            selected = state.statusFilter == status,
                            onClick = { callbacks.onStatusChange(status) }
                        )
                    }
                }
            }
            FilterSection(title = stringResource(R.string.filter_categories_label)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    categories.forEach { category ->
                        val selected = state.categoryFilter == category
                        StitchPillChip(
                            label = categoryLabel(category),
                            selected = selected,
                            onClick = {
                                callbacks.onCategoryChange(if (selected) null else category)
                            }
                        )
                    }
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StitchButton(
                label = stringResource(R.string.filter_clear_action),
                onClick = callbacks.onClearFilters,
                modifier = Modifier.weight(1f),
                kind = StitchButtonKind.CANVAS
            )
            StitchButton(
                label = stringResource(R.string.filter_view_label),
                onClick = onDismiss,
                modifier = Modifier.weight(1f),
                kind = StitchButtonKind.EMERALD
            )
        }
    }
}

@Composable
private fun FilterSection(
    title: String,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title.uppercase(),
            style = StitchType.sans(11.sp, FontWeight.SemiBold, lineHeight = 14.sp, tracking = 0.6.sp),
            color = Stitch.slate
        )
        content()
    }
}

@Composable
private fun statusFilterLabel(status: HomeStatusFilter): String = stringResource(
    when (status) {
        HomeStatusFilter.ALL -> R.string.filter_all
        HomeStatusFilter.ACTIVE -> R.string.filter_active
        HomeStatusFilter.PAUSED -> R.string.filter_paused
        HomeStatusFilter.CANCELLED -> R.string.filter_cancelled
    }
)

@Composable
private fun sortLabel(sort: HomeSort): String = stringResource(
    when (sort) {
        HomeSort.DATE -> R.string.home_sort_date
        HomeSort.NAME -> R.string.home_sort_name
        HomeSort.COST_HIGH_TO_LOW -> R.string.home_sort_cost_high
        HomeSort.COST_LOW_TO_HIGH -> R.string.home_sort_cost_low
    }
)

@Composable
private fun PassReviewSheet(
    entry: UrgentEntry,
    callbacks: HomeCallbacks,
    onDismiss: () -> Unit
) {
    val item = entry.item ?: return
    val isTrial = entry.kind == UrgentKind.TRIAL
    val isOverdue = entry.kind == UrgentKind.OVERDUE
    val pill = when {
        isOverdue -> stringResource(R.string.agenda_overdue)
        isTrial -> stringResource(R.string.home_ends_in_days, entry.days.coerceAtLeast(0).toInt())
        entry.days == 0L -> stringResource(R.string.home_due_today)
        else -> stringResource(R.string.home_due_in_days, entry.days.toInt())
    }
    val subtitle = if (isTrial) {
        stringResource(
            R.string.home_trial_ends_meta,
            formatShortDate(item.nextRenewalEpochDay)
        )
    } else {
        stringResource(R.string.payment_due_on, formatShortDate(item.nextRenewalEpochDay))
    }
    val amountText = stringResource(
        R.string.home_pass_amount,
        MoneyUtils.format(item.costMinor, item.currencyCode),
        recurrenceLabel(item.recurrence).lowercase()
    )
    val billingText = when {
        isTrial -> stringResource(R.string.home_billing_auto_renews, formatShortDate(item.nextRenewalEpochDay))
        isOverdue -> stringResource(R.string.home_payment_overdue_days, (-entry.days).coerceAtLeast(0).toInt())
        else -> stringResource(R.string.payment_due_on, formatShortDate(item.nextRenewalEpochDay))
    }
    StitchSheet(onDismiss = onDismiss) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ServiceMonogram(name = item.name, size = 44.dp)
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = item.name,
                        style = StitchType.display(17.sp, FontWeight.SemiBold, lineHeight = 22.sp),
                        color = Stitch.ink,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    SolidCrimsonPill(text = pill)
                }
                Spacer(Modifier.height(4.dp))
                StitchBody(text = subtitle, size = 13.sp, tabular = true, maxLines = 2)
            }
            CircleIconButton(
                icon = Ms.Close,
                contentDescription = stringResource(R.string.cancel_label),
                onClick = onDismiss,
                size = 32.dp,
                iconSize = 18.dp,
                container = Stitch.canvas,
                bordered = false
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            SheetInfoRow(
                label = stringResource(R.string.home_renewal_amount),
                value = amountText,
                shape = RenewalTheme.shapes.rowShape(0, 3)
            )
            SheetInfoRow(
                label = stringResource(R.string.billing_label),
                value = billingText,
                shape = RenewalTheme.shapes.rowShape(1, 3)
            )
            SheetInfoRow(
                label = stringResource(R.string.home_payment_method),
                value = stringResource(R.string.home_payment_method_value),
                shape = RenewalTheme.shapes.rowShape(2, 3)
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            StitchButton(
                label = stringResource(
                    if (isTrial) R.string.home_cancel_trial_full else R.string.home_confirm_paid
                ),
                onClick = {
                    if (isTrial) callbacks.onCancel(item) else callbacks.onMarkPaid(item)
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth(),
                kind = StitchButtonKind.EMERALD
            )
            StitchButton(
                label = stringResource(
                    if (isTrial) R.string.home_keep_remind_1d else R.string.snooze_3d
                ),
                onClick = {
                    callbacks.onSnooze(item, if (isTrial) 1 else 3)
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth(),
                kind = StitchButtonKind.CANVAS
            )
        }
    }
}

@Composable
private fun SheetInfoRow(
    label: String,
    value: String,
    shape: androidx.compose.ui.graphics.Shape
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Stitch.canvas)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = label,
            style = StitchType.sans(13.sp, FontWeight.Normal, lineHeight = 18.sp),
            color = Stitch.slate,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = StitchType.sans(13.sp, FontWeight.SemiBold, lineHeight = 18.sp, tabular = true),
            color = Stitch.ink,
            textAlign = TextAlign.End,
            maxLines = 2
        )
    }
}
