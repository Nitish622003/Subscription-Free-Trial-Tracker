package com.app.myapplication.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.app.myapplication.R
import com.app.myapplication.domain.CalendarOccurrences
import com.app.myapplication.domain.DateUtils
import com.app.myapplication.domain.MoneyUtils
import com.app.myapplication.ui.AppViewModel
import com.app.myapplication.ui.components.AppButton
import com.app.myapplication.ui.components.AppButtonStyle
import com.app.myapplication.ui.components.AppCard
import com.app.myapplication.ui.components.AppFilterChip
import com.app.myapplication.ui.components.AppIconButton
import com.app.myapplication.ui.components.AppIconButtonStyle
import com.app.myapplication.ui.components.AppIcons
import com.app.myapplication.ui.components.IconTile
import com.app.myapplication.ui.components.ListRow
import com.app.myapplication.ui.components.SectionTitle
import com.app.myapplication.ui.components.UrgencyPill
import com.app.myapplication.ui.components.categoryColorPair
import com.app.myapplication.ui.components.categoryIcon
import com.app.myapplication.ui.components.compactCurrencyTotals
import com.app.myapplication.ui.components.itemsLabel
import com.app.myapplication.ui.components.recurrenceLabel
import com.app.myapplication.ui.components.rememberDateFormatter
import com.app.myapplication.ui.components.renewalPressScale
import com.app.myapplication.ui.theme.HapticSemantic
import com.app.myapplication.ui.theme.Layout
import com.app.myapplication.ui.theme.RenewalTheme
import com.app.myapplication.ui.theme.Spacing
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

@Composable
fun CalendarScreen(
    vm: AppViewModel,
    onOpenItem: (Long) -> Unit,
    onOpenInsights: () -> Unit,
) {
    val items by vm.items.collectAsStateWithLifecycle()
    var monthEpochDay by rememberSaveable { mutableStateOf(LocalDate.now().withDayOfMonth(1).toEpochDay()) }
    var selectedEpochDay by rememberSaveable { mutableStateOf(LocalDate.now().toEpochDay()) }
    var showMonthPicker by rememberSaveable { mutableStateOf(false) }
    val month = YearMonth.from(LocalDate.ofEpochDay(monthEpochDay))
    val monthFormatter = rememberDateFormatter("MMMM yyyy")
    val dateFormatter = rememberDateFormatter()
    val dayFormatter = rememberDateFormatter("EEEE, d MMMM yyyy")
    val selected = LocalDate.ofEpochDay(selectedEpochDay)
    val today = remember { LocalDate.now() }
    val summary = remember(items, month) { CalendarOccurrences.summarize(items, month) }
    val haptics = RenewalTheme.haptics
    val selectedOccurrences = summary.byDay[selected].orEmpty()
    val bulk = rememberBulkSelectionState()
    val bulkSelectableIds = remember(selectedOccurrences) { selectedOccurrences.map { it.item.id }.toSet() }
    LaunchedEffect(items) { bulk.prune(items.map { it.id }.toSet()) }
    val dowLabels = listOf(
        stringResource(R.string.calendar_dow_mon),
        stringResource(R.string.calendar_dow_tue),
        stringResource(R.string.calendar_dow_wed),
        stringResource(R.string.calendar_dow_thu),
        stringResource(R.string.calendar_dow_fri),
        stringResource(R.string.calendar_dow_sat),
        stringResource(R.string.calendar_dow_sun)
    )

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
            item(key = "header", contentType = "calendar_header") {
                CalendarHeader()
            }
            item(key = "month", contentType = "calendar_month") {
                MonthCard(
                    month = month,
                    today = today,
                    selected = selected,
                    summary = summary,
                    dowLabels = dowLabels,
                    monthFormatter = monthFormatter,
                    dayFormatter = dayFormatter,
                    onPrevMonth = {
                        haptics.perform(HapticSemantic.Selection)
                        monthEpochDay = month.minusMonths(1).atDay(1).toEpochDay()
                    },
                    onNextMonth = {
                        haptics.perform(HapticSemantic.Selection)
                        monthEpochDay = month.plusMonths(1).atDay(1).toEpochDay()
                    },
                    onToday = {
                        haptics.perform(HapticSemantic.Selection)
                        monthEpochDay = today.withDayOfMonth(1).toEpochDay()
                        selectedEpochDay = today.toEpochDay()
                    },
                    onOpenPicker = { showMonthPicker = true },
                    onSelectDay = { date ->
                        haptics.perform(HapticSemantic.Selection)
                        selectedEpochDay = date.toEpochDay()
                    },
                    onSwipeMonth = { delta ->
                        haptics.perform(HapticSemantic.Selection)
                        monthEpochDay = month.plusMonths(delta).atDay(1).toEpochDay()
                    }
                )
            }
            if (summary.repeats.isNotEmpty()) {
                item(key = "repeats", contentType = "calendar_repeats") {
                    RepeatsSection(repeats = summary.repeats)
                }
            }
            item(key = "day-header", contentType = "calendar_day_header") {
                SelectedDayHeader(
                    selected = selected,
                    occurrences = selectedOccurrences,
                    dateFormatter = dateFormatter
                )
            }
            if (selectedOccurrences.isEmpty()) {
                item(key = "day-empty", contentType = "calendar_day_empty") {
                    AppCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = stringResource(R.string.calendar_empty_day),
                            style = RenewalTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(
                    selectedOccurrences,
                    key = { it.date.toEpochDay().toString() + "-" + it.item.id },
                    contentType = { "calendar_occurrence" }
                ) { occ ->
                    CalendarAgendaRow(
                        occurrence = occ,
                        bulkActive = bulk.active,
                        selected = occ.item.id in bulk.selectedIds,
                        onOpenItem = onOpenItem,
                        onToggleSelection = { id -> bulk.toggle(id) },
                        onStartSelection = { id -> bulk.start(id) },
                        onMarkPaid = { vm.markPaid(occ.item) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            item(key = "footer", contentType = "calendar_footer") {
                CalendarFooter(onOpenInsights = onOpenInsights)
            }
        }
        BulkSelectionBar(
            vm = vm,
            items = items,
            selectableIds = bulkSelectableIds,
            state = bulk,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(horizontal = Layout.edge, vertical = Spacing.xs)
        )
    }
    if (showMonthPicker) {
        MonthYearPickerDialog(
            initial = month,
            onDismiss = { showMonthPicker = false },
            onSelect = { picked ->
                haptics.perform(HapticSemantic.Selection)
                monthEpochDay = picked.atDay(1).toEpochDay()
                showMonthPicker = false
            }
        )
    }
}

@Composable
private fun CalendarHeader() {
    val colors = MaterialTheme.colorScheme
    Column {
        Text(
            text = stringResource(R.string.calendar_title),
            style = RenewalTheme.typography.displaySmall,
            color = colors.onBackground
        )
        Spacer(Modifier.height(Spacing.xxs))
        Text(
            text = stringResource(R.string.calendar_paused_note),
            style = RenewalTheme.typography.bodySmall,
            color = colors.onSurfaceVariant
        )
    }
}

@Composable
private fun MonthCard(
    month: YearMonth,
    today: LocalDate,
    selected: LocalDate,
    summary: CalendarOccurrences.MonthSummary,
    dowLabels: List<String>,
    monthFormatter: DateTimeFormatter,
    dayFormatter: DateTimeFormatter,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onToday: () -> Unit,
    onOpenPicker: () -> Unit,
    onSelectDay: (LocalDate) -> Unit,
    onSwipeMonth: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val monthCount = summary.byDay.values.sumOf { it.size }
    val totalsText = compactCurrencyTotals(summary.totalMinorByCurrency)
    AppCard(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = Spacing.xs, vertical = Spacing.sm)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AppIconButton(
                icon = AppIcons.ChevronLeft,
                contentDescription = stringResource(R.string.calendar_prev_month),
                onClick = onPrevMonth,
                style = AppIconButtonStyle.TONAL
            )
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = Layout.touchTarget)
                        .clip(RenewalTheme.shapes.shape)
                        .clickable(role = Role.Button, onClick = onOpenPicker)
                        .padding(horizontal = Spacing.xs),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = month.atDay(1).format(monthFormatter),
                        style = RenewalTheme.typography.titleLarge,
                        color = colors.onSurface,
                        textAlign = TextAlign.Center
                    )
                }
                if (monthCount == 0) {
                    Text(
                        text = stringResource(R.string.calendar_empty_month),
                        style = RenewalTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                } else {
                    Text(
                        text = pluralStringResource(
                            R.plurals.calendar_month_count,
                            monthCount,
                            monthCount
                        ),
                        style = RenewalTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = if (totalsText.isBlank()) {
                            stringResource(R.string.calendar_no_paid)
                        } else {
                            stringResource(R.string.calendar_month_total, totalsText)
                        },
                        style = RenewalTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
            AppIconButton(
                icon = AppIcons.ChevronRight,
                contentDescription = stringResource(R.string.calendar_next_month),
                onClick = onNextMonth,
                style = AppIconButtonStyle.TONAL
            )
        }
        Spacer(Modifier.height(Spacing.xs))
        AppButton(
            label = stringResource(R.string.calendar_today),
            onClick = onToday,
            style = AppButtonStyle.TEXT,
            compact = true
        )
        Spacer(Modifier.height(Spacing.xxs))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .pointerInput(month) {
                    var accumulated = 0f
                    detectHorizontalDragGestures(
                        onDragStart = { accumulated = 0f },
                        onDragEnd = {
                            val threshold = size.width * 0.25f
                            if (accumulated <= -threshold) {
                                onSwipeMonth(1L)
                            } else if (accumulated >= threshold) {
                                onSwipeMonth(-1L)
                            }
                        }
                    ) { _, dragAmount -> accumulated += dragAmount }
                }
        ) {
            DayOfWeekRow(labels = dowLabels)
            Spacer(Modifier.height(Spacing.xxs))
            val leadingBlanks = month.atDay(1).dayOfWeek.value - DayOfWeek.MONDAY.value
            val cells = leadingBlanks + month.lengthOfMonth()
            val rowCount = (cells + 6) / 7
            for (r in 0 until rowCount) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    for (c in 0 until 7) {
                        val idx = r * 7 + c
                        val dayNum = idx - leadingBlanks + 1
                        if (dayNum in 1..month.lengthOfMonth()) {
                            val date = month.atDay(dayNum)
                            CalendarDayCell(
                                date = date,
                                today = today,
                                selected = date == selected,
                                occurrences = summary.byDay[date].orEmpty(),
                                dayFormatter = dayFormatter,
                                onClick = { onSelectDay(date) },
                                modifier = Modifier.weight(1f)
                            )
                        } else {
                            Spacer(
                                Modifier
                                    .weight(1f)
                                    .heightIn(min = Layout.touchTarget)
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(Spacing.xs))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(RenewalTheme.shapes.pillShape)
                    .background(colors.error)
            )
            Spacer(Modifier.width(Spacing.xs))
            Text(
                text = stringResource(R.string.calendar_urgent_dot),
                style = RenewalTheme.typography.bodySmall,
                color = colors.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun DayOfWeekRow(labels: List<String>) {
    Row(modifier = Modifier.fillMaxWidth()) {
        labels.forEach { label ->
            Text(
                text = label,
                style = RenewalTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun CalendarDayCell(
    date: LocalDate,
    today: LocalDate,
    selected: Boolean,
    occurrences: List<CalendarOccurrences.Occurrence>,
    dayFormatter: DateTimeFormatter,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val isToday = date == today
    val isSelected = selected
    val hasAny = occurrences.isNotEmpty()
    val hasUrgent = occurrences.any {
        it.item.isActive && DateUtils.daysUntil(it.date, today) in 0..2
    }
    val interactionSource = remember { MutableInteractionSource() }
    val dayTotal = occurrences.filter { it.item.costMinor > 0L }.sumOf { it.item.costMinor }
    val currency = occurrences.firstOrNull()?.item?.currencyCode
    val countLabel = itemsLabel(occurrences.size)
    val urgentLegend = stringResource(R.string.calendar_urgent_dot)
    val parts = buildList {
        add(date.format(dayFormatter))
        if (occurrences.isNotEmpty()) add(countLabel)
        if (dayTotal > 0L && currency != null) add(MoneyUtils.format(dayTotal, currency))
        if (hasUrgent) add(urgentLegend)
    }
    val description = when (parts.size) {
        1 -> parts[0]
        2 -> stringResource(R.string.meta_pair, parts[0], parts[1])
        3 -> stringResource(R.string.a11y_card_summary, parts[0], parts[1], parts[2])
        else -> stringResource(
            R.string.a11y_card_summary,
            parts[0],
            parts[1],
            stringResource(R.string.meta_pair, parts[2], parts[3])
        )
    }
    val container = when {
        isSelected -> colors.primary
        isToday -> colors.primaryContainer
        else -> Color.Transparent
    }
    val content = when {
        isSelected -> colors.onPrimary
        isToday -> colors.onPrimaryContainer
        else -> colors.onSurface
    }
    val shape = RenewalTheme.shapes.shape
    Box(
        modifier = modifier
            .heightIn(min = Layout.touchTarget)
            .renewalPressScale(interactionSource, pressedScale = 0.94f)
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = colors.primary),
                role = Role.Button,
                onClick = onClick
            )
            .semantics {
                contentDescription = description
                if (isSelected) this.selected = true
            }
            .padding(2.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = Layout.touchTarget - Spacing.xxs)
                .clip(shape)
                .background(container, shape)
                .then(
                    if (isToday && !isSelected) {
                        Modifier.border(Layout.hairline, colors.primary, shape)
                    } else {
                        Modifier
                    }
                )
                .padding(vertical = Spacing.xxs),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = date.dayOfMonth.toString(),
                    style = RenewalTheme.typography.labelMedium,
                    color = content,
                    maxLines = 1,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(Spacing.xxs))
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(RenewalTheme.shapes.pillShape)
                        .background(
                            when {
                                hasUrgent -> if (isSelected) colors.onPrimary else colors.error
                                hasAny -> if (isSelected) colors.onPrimary else colors.primary
                                else -> Color.Transparent
                            }
                        )
                )
            }
        }
    }
}

@Composable
private fun RepeatsSection(repeats: List<CalendarOccurrences.ItemMonthSummary>) {
    val colors = MaterialTheme.colorScheme
    Column {
        SectionTitle(title = stringResource(R.string.calendar_repeats_title))
        Spacer(Modifier.height(Spacing.xs))
        AppCard(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = Spacing.md, vertical = Spacing.xs)
        ) {
            repeats.forEachIndexed { index, repeat ->
                val totalText = if (repeat.totalMinor > 0L) {
                    MoneyUtils.format(repeat.totalMinor, repeat.item.currencyCode)
                } else {
                    stringResource(R.string.free_label)
                }
                Text(
                    text = stringResource(
                        R.string.calendar_repeat_row,
                        repeat.item.name,
                        repeat.count,
                        totalText
                    ),
                    style = RenewalTheme.typography.bodyMedium,
                    color = colors.onSurface,
                    modifier = Modifier.padding(vertical = Spacing.xs)
                )
                if (index != repeats.lastIndex) {
                    HorizontalDivider(color = colors.outlineVariant)
                }
            }
        }
    }
}

@Composable
private fun SelectedDayHeader(
    selected: LocalDate,
    occurrences: List<CalendarOccurrences.Occurrence>,
    dateFormatter: DateTimeFormatter
) {
    val colors = MaterialTheme.colorScheme
    val dayTotals = occurrences
        .filter { it.item.costMinor > 0L }
        .groupBy { it.item.currencyCode }
        .mapValues { (_, list) -> list.sumOf { it.item.costMinor } }
    val dayTotalText = compactCurrencyTotals(dayTotals)
    val dateText = selected.format(dateFormatter)
    Column(modifier = Modifier.padding(top = Spacing.xs)) {
        SectionTitle(title = stringResource(R.string.calendar_day_selected))
        Spacer(Modifier.height(Spacing.xxs))
        Text(
            text = if (dayTotalText.isBlank()) {
                dateText
            } else {
                stringResource(R.string.meta_pair, dateText, dayTotalText)
            },
            style = RenewalTheme.typography.titleSmall,
            color = colors.onSurface
        )
    }
}

@Composable
private fun CalendarAgendaRow(
    occurrence: CalendarOccurrences.Occurrence,
    bulkActive: Boolean,
    selected: Boolean,
    onOpenItem: (Long) -> Unit,
    onToggleSelection: (Long) -> Unit,
    onStartSelection: (Long) -> Unit,
    onMarkPaid: () -> Unit,
    modifier: Modifier = Modifier
) {
    val item = occurrence.item
    val colors = MaterialTheme.colorScheme
    val haptics = RenewalTheme.haptics
    val (container, content) = categoryColorPair(item.category)
    val amountText = if (item.costMinor > 0L) {
        MoneyUtils.format(item.costMinor, item.currencyCode)
    } else {
        stringResource(R.string.free_label)
    }
    AppCard(
        modifier = modifier.fillMaxWidth(),
        containerColor = if (selected) colors.primaryContainer else colors.surfaceContainer,
        contentColor = if (selected) colors.onPrimaryContainer else colors.onSurface,
        border = BorderStroke(
            Layout.hairline,
            if (selected) colors.primary else colors.outlineVariant
        ),
        contentPadding = PaddingValues(0.dp)
    ) {
        ListRow(
            title = item.name,
            subtitle = stringResource(
                R.string.meta_pair,
                recurrenceLabel(item.recurrence),
                amountText
            ),
            leadingContent = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (bulkActive) {
                        Checkbox(checked = selected, onCheckedChange = null)
                        Spacer(Modifier.width(Spacing.xxs))
                    }
                    IconTile(
                        icon = categoryIcon(item.category),
                        container = container,
                        content = content,
                        size = Spacing.xxxl
                    )
                }
            },
            selected = selected,
            titleMaxLines = Int.MAX_VALUE,
            subtitleMaxLines = Int.MAX_VALUE,
            onClick = {
                haptics.perform(HapticSemantic.Selection)
                if (bulkActive) onToggleSelection(item.id) else onOpenItem(item.id)
            },
            onLongClick = { onStartSelection(item.id) }
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = Spacing.md, end = Spacing.xs, bottom = Spacing.xs),
            verticalAlignment = Alignment.CenterVertically
        ) {
            UrgencyPill(item)
            if (!bulkActive && item.isActive) {
                Spacer(Modifier.weight(1f))
                AppButton(
                    label = stringResource(R.string.mark_paid),
                    onClick = onMarkPaid,
                    style = AppButtonStyle.TEXT,
                    compact = true
                )
            }
        }
    }
}

@Composable
private fun CalendarFooter(onOpenInsights: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = AppIcons.Info,
            contentDescription = null,
            tint = colors.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(Spacing.xs))
        Text(
            text = stringResource(R.string.calendar_no_paid),
            style = RenewalTheme.typography.bodySmall,
            color = colors.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(Spacing.xxs))
        AppButton(
            label = stringResource(R.string.insights_route),
            onClick = onOpenInsights,
            style = AppButtonStyle.TEXT,
            compact = true
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MonthYearPickerDialog(
    initial: YearMonth,
    onDismiss: () -> Unit,
    onSelect: (YearMonth) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    var year by rememberSaveable(initial) { mutableIntStateOf(initial.year) }
    val monthShort = rememberDateFormatter("MMM")
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RenewalTheme.shapes.shape,
        containerColor = colors.surfaceContainerHigh,
        title = {
            Text(
                text = stringResource(R.string.calendar_month_picker),
                style = RenewalTheme.typography.titleLarge,
                color = colors.onSurface
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AppIconButton(
                        icon = AppIcons.ChevronLeft,
                        contentDescription = stringResource(R.string.calendar_prev_year),
                        onClick = { year -= 1 },
                        style = AppIconButtonStyle.TONAL
                    )
                    Text(
                        text = year.toString(),
                        style = RenewalTheme.typography.titleLarge,
                        color = colors.onSurface,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                    AppIconButton(
                        icon = AppIcons.ChevronRight,
                        contentDescription = stringResource(R.string.calendar_next_year),
                        onClick = { year += 1 },
                        style = AppIconButtonStyle.TONAL
                    )
                }
                Spacer(Modifier.height(Spacing.sm))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                    verticalArrangement = Arrangement.spacedBy(Spacing.xs)
                ) {
                    (1..12).forEach { monthNumber ->
                        val candidate = YearMonth.of(year, monthNumber)
                        AppFilterChip(
                            label = candidate.atDay(1).format(monthShort),
                            selected = candidate == initial,
                            onClick = { onSelect(candidate) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            AppButton(
                label = stringResource(R.string.cancel_label),
                onClick = onDismiss,
                style = AppButtonStyle.TEXT,
                compact = true
            )
        }
    )
}
