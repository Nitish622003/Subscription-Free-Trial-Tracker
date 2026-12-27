package com.app.myapplication.ui.screens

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.os.ConfigurationCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.app.myapplication.R
import com.app.myapplication.domain.CalendarOccurrences
import com.app.myapplication.domain.DateUtils
import com.app.myapplication.domain.MoneyUtils
import com.app.myapplication.domain.RenewalCategory
import com.app.myapplication.ui.AppViewModel
import com.app.myapplication.ui.components.AppButton
import com.app.myapplication.ui.components.AppButtonStyle
import com.app.myapplication.ui.components.AppFilterChip
import com.app.myapplication.ui.components.AppIconButton
import com.app.myapplication.ui.components.AppIconButtonStyle
import com.app.myapplication.ui.components.ListRow
import com.app.myapplication.ui.components.Ms
import com.app.myapplication.ui.components.ServiceMonogram
import com.app.myapplication.ui.components.Stitch
import com.app.myapplication.ui.components.StitchPill
import com.app.myapplication.ui.components.SurfaceCard
import com.app.myapplication.ui.components.UrgencyPill
import com.app.myapplication.ui.components.categoryLabel
import com.app.myapplication.ui.components.compactCurrencyTotals
import com.app.myapplication.ui.components.itemsLabel
import com.app.myapplication.ui.components.relativeLabel
import com.app.myapplication.ui.components.rememberDateFormatter
import com.app.myapplication.ui.components.renewalPressScale
import com.app.myapplication.ui.components.rowShape
import com.app.myapplication.ui.theme.AutoSizePresets
import com.app.myapplication.ui.theme.HapticSemantic
import com.app.myapplication.ui.theme.Layout
import com.app.myapplication.ui.theme.RenewalTheme
import com.app.myapplication.ui.theme.Spacing
import com.app.myapplication.ui.theme.StitchSpacing
import com.app.myapplication.ui.theme.withTnum
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle as JavaTextStyle
import java.util.Locale

@Composable
fun CalendarScreen(
    vm: AppViewModel,
    onOpenItem: (Long) -> Unit,
    onOpenInsights: () -> Unit,
    onAdd: () -> Unit = {}
) {
    val items by vm.items.collectAsStateWithLifecycle()
    val weekStartMonday by vm.settings.weekStartMonday.collectAsStateWithLifecycle(initialValue = false)
    val firstDayOfWeek = if (weekStartMonday) DayOfWeek.MONDAY else DayOfWeek.SUNDAY
    var monthEpochDay by rememberSaveable { mutableStateOf(LocalDate.now().withDayOfMonth(1).toEpochDay()) }
    var selectedEpochDay by rememberSaveable { mutableStateOf(LocalDate.now().toEpochDay()) }
    var showMonthPicker by rememberSaveable { mutableStateOf(false) }
    val month = YearMonth.from(LocalDate.ofEpochDay(monthEpochDay))
    val monthFormatter = rememberDateFormatter("MMMM yyyy")
    val monthNameFormatter = rememberDateFormatter("MMMM")
    val shortDayFormatter = rememberDateFormatter("MMM d")
    val dayFormatter = rememberDateFormatter("EEEE, d MMMM yyyy")
    val selected = LocalDate.ofEpochDay(selectedEpochDay)
    val today = remember { LocalDate.now() }
    val summary = remember(items, month) { CalendarOccurrences.summarize(items, month) }
    val haptics = RenewalTheme.haptics
    val selectedOccurrences = summary.byDay[selected].orEmpty()
    val restOfMonth = remember(summary.byDay, selected) {
        summary.byDay.values
            .flatten()
            .filter { it.date.isAfter(selected) }
            .sortedWith(compareBy<CalendarOccurrences.Occurrence> { it.date }.thenBy { it.item.name.lowercase() })
    }
    val bulk = rememberBulkSelectionState()
    val bulkSelectableIds = remember(selectedOccurrences) { selectedOccurrences.map { it.item.id }.toSet() }
    LaunchedEffect(items) { bulk.prune(items.map { it.id }.toSet()) }
    val onToggleSelection: (Long) -> Unit = { id -> bulk.toggle(id) }
    val onStartSelection: (Long) -> Unit = { id -> bulk.start(id) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Stitch.canvas)
    ) {
        LazyColumn(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .widthIn(max = 412.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(
                start = Layout.edge,
                end = Layout.edge,
                top = Spacing.xs,
                bottom = Layout.dockClearance
            ),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            item(key = "header", contentType = "calendar_header") {
                CalendarHeader(
                    today = today,
                    onToday = {
                        haptics.perform(HapticSemantic.Selection)
                        monthEpochDay = today.withDayOfMonth(1).toEpochDay()
                        selectedEpochDay = today.toEpochDay()
                    },
                    onAdd = onAdd
                )
            }
            item(key = "month", contentType = "calendar_month") {
                MonthCard(
                    month = month,
                    today = today,
                    selected = selected,
                    firstDayOfWeek = firstDayOfWeek,
                    summary = summary,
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
            item(key = "selected-day", contentType = "calendar_day") {
                SelectedDaySection(
                    selected = selected,
                    today = today,
                    occurrences = selectedOccurrences,
                    bulk = bulk,
                    shortDayFormatter = shortDayFormatter,
                    onOpenItem = onOpenItem,
                    onAdd = onAdd,
                    onToggleSelection = onToggleSelection,
                    onStartSelection = onStartSelection,
                    onMarkPaid = { occurrence -> vm.markPaid(occurrence.item) }
                )
            }
            if (restOfMonth.isNotEmpty()) {
                item(key = "rest-of-month", contentType = "calendar_rest") {
                    RestOfMonthSection(
                        monthName = month.atDay(1).format(monthNameFormatter),
                        occurrences = restOfMonth,
                        today = today,
                        bulk = bulk,
                        shortDayFormatter = shortDayFormatter,
                        onOpenItem = onOpenItem,
                        onToggleSelection = onToggleSelection,
                        onStartSelection = onStartSelection,
                        onMarkPaid = { occurrence -> vm.markPaid(occurrence.item) }
                    )
                }
            }
            if (summary.repeats.isNotEmpty()) {
                item(key = "repeats", contentType = "calendar_repeats") {
                    RepeatsSection(repeats = summary.repeats)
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
private fun CalendarHeader(
    today: LocalDate,
    onToday: () -> Unit,
    onAdd: () -> Unit
) {
    val shortFormatter = rememberDateFormatter("MMM d")
    val todayPillText = stringResource(
        R.string.meta_pair,
        stringResource(R.string.calendar_today),
        today.format(shortFormatter)
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = stringResource(R.string.calendar_title),
            style = RenewalTheme.typography.screenTitle,
            color = Stitch.ink,
            maxLines = 1,
            softWrap = false,
            autoSize = AutoSizePresets.screenTitle,
            modifier = Modifier.weight(1f, fill = false)
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs)
        ) {
            Box(
                modifier = Modifier
                    .heightIn(min = Layout.touchTarget)
                    .clip(RenewalTheme.shapes.pillShape)
                    .clickable(role = Role.Button, onClick = onToday),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = todayPillText,
                    style = RenewalTheme.typography.pillText.withTnum(),
                    color = Stitch.emeraldInk,
                    maxLines = 1,
                    modifier = Modifier
                        .clip(RenewalTheme.shapes.pillShape)
                        .background(Stitch.card)
                        .border(1.dp, Stitch.hairline, RenewalTheme.shapes.pillShape)
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
            Box(
                modifier = Modifier
                    .width(40.dp)
                    .heightIn(min = Layout.touchTarget)
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = onAdd),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Stitch.card)
                        .border(1.dp, Stitch.hairline, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Ms.Add,
                        contentDescription = stringResource(R.string.add_item_desc),
                        tint = Stitch.ink,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MonthNavButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .width(36.dp)
            .heightIn(min = Layout.touchTarget)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(Stitch.canvas),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = Stitch.slate,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun MonthCard(
    month: YearMonth,
    today: LocalDate,
    selected: LocalDate,
    firstDayOfWeek: DayOfWeek,
    summary: CalendarOccurrences.MonthSummary,
    monthFormatter: DateTimeFormatter,
    dayFormatter: DateTimeFormatter,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onOpenPicker: () -> Unit,
    onSelectDay: (LocalDate) -> Unit,
    onSwipeMonth: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val monthCount = summary.byDay.values.sumOf { it.size }
    val totalsText = compactCurrencyTotals(summary.totalMinorByCurrency)
    val countSummary = pluralStringResource(R.plurals.calendar_month_count, monthCount, monthCount)
    val monthTotalSummary = if (totalsText.isBlank()) {
        stringResource(R.string.calendar_no_paid)
    } else {
        stringResource(R.string.calendar_month_total, totalsText)
    }
    val summaryDescription = countSummary + ", " + monthTotalSummary
    val scheduledText = if (monthCount == 0) {
        stringResource(R.string.calendar_empty_month)
    } else {
        stringResource(R.string.calendar_scheduled_count, monthCount)
    }
    SurfaceCard(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(20.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(Spacing.md)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.xxs)
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MonthNavButton(
                        icon = Ms.ChevronLeft,
                        contentDescription = stringResource(R.string.calendar_prev_month),
                        onClick = onPrevMonth
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = Layout.touchTarget)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(role = Role.Button, onClick = onOpenPicker),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = month.atDay(1).format(monthFormatter),
                            style = RenewalTheme.typography.rowTitle,
                            color = Stitch.ink,
                            maxLines = 1,
                            softWrap = false,
                            autoSize = AutoSizePresets.rowTitle,
                            textAlign = TextAlign.Center
                        )
                    }
                    MonthNavButton(
                        icon = Ms.ChevronRight,
                        contentDescription = stringResource(R.string.calendar_next_month),
                        onClick = onNextMonth
                    )
                }
                if (totalsText.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .clip(RenewalTheme.shapes.pillShape)
                            .background(Stitch.emeraldPill)
                            .semantics(mergeDescendants = true) {
                                contentDescription = summaryDescription
                            }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.calendar_monthly_pill, totalsText),
                            style = RenewalTheme.typography.pillText.withTnum(),
                            color = Stitch.emeraldInk,
                            maxLines = 1,
                            softWrap = false,
                            autoSize = AutoSizePresets.pill
                        )
                    }
                }
            }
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
                DayOfWeekRow(firstDayOfWeek = firstDayOfWeek)
                Spacer(Modifier.height(Spacing.xxs))
                val leadingBlanks = (month.atDay(1).dayOfWeek.value - firstDayOfWeek.value + 7) % 7
                val cells = leadingBlanks + month.lengthOfMonth()
                val rowCount = (cells + 6) / 7
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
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
            }
            Column(modifier = Modifier.fillMaxWidth()) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(Layout.hairline)
                        .background(Stitch.track)
                )
                Spacer(Modifier.height(Spacing.xs))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LegendDot(color = Stitch.emerald)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.calendar_due_legend),
                        style = RenewalTheme.typography.compactCardMeta,
                        color = Stitch.slate,
                        maxLines = 1
                    )
                    Spacer(Modifier.width(12.dp))
                    LegendDot(color = Stitch.crimson)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.calendar_legend_urgent),
                        style = RenewalTheme.typography.compactCardMeta,
                        color = Stitch.slate,
                        maxLines = 1
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = scheduledText,
                        style = RenewalTheme.typography.compactCardMeta,
                        color = Stitch.slate,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color) {
    Box(
        modifier = Modifier
            .size(8.dp)
            .clip(CircleShape)
            .background(color)
    )
}

@Composable
private fun DayOfWeekRow(firstDayOfWeek: DayOfWeek) {
    val configuration = LocalConfiguration.current
    val locale = ConfigurationCompat.getLocales(configuration).get(0) ?: Locale.ROOT
    val daysOfWeek = remember(firstDayOfWeek) {
        List(7) { offset -> DayOfWeek.of(((firstDayOfWeek.value - 1 + offset) % 7) + 1) }
    }
    Row(modifier = Modifier.fillMaxWidth()) {
        daysOfWeek.forEach { day ->
            Text(
                text = day.getDisplayName(JavaTextStyle.NARROW, locale),
                style = RenewalTheme.typography.compactCardMeta.copy(fontWeight = FontWeight.SemiBold),
                color = Stitch.slate,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
                maxLines = 1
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
    val isToday = date == today
    val hasAny = occurrences.isNotEmpty()
    val hasUrgent = occurrences.any { occurrence ->
        val days = DateUtils.daysUntil(occurrence.date, today)
        days < 0L || occurrence.item.category == RenewalCategory.TRIAL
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
    val tileShape = RoundedCornerShape(12.dp)
    val container = when {
        selected -> Stitch.emeraldSolid
        isToday -> Stitch.emeraldPill
        else -> Color.Transparent
    }
    val content = when {
        selected -> Stitch.onEmeraldSolid
        isToday -> Stitch.emeraldInk
        else -> Stitch.ink
    }
    val dotColor = when {
        !hasAny -> Color.Transparent
        selected -> Stitch.onEmeraldSolid
        hasUrgent -> Stitch.crimson
        else -> Stitch.emerald
    }
    Box(
        modifier = modifier
            .heightIn(min = Layout.touchTarget)
            .renewalPressScale(interactionSource, pressedScale = 0.94f)
            .clip(tileShape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = Stitch.emerald),
                role = Role.Button,
                onClick = onClick
            )
            .semantics {
                contentDescription = description
                if (selected) this.selected = true
            }
            .padding(2.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 38.dp)
                .fillMaxWidth()
                .heightIn(min = Layout.touchTarget - Spacing.xxs)
                .clip(tileShape)
                .background(container, tileShape)
                .then(
                    if (isToday && !selected) {
                        Modifier.border(1.dp, Stitch.emerald, tileShape)
                    } else {
                        Modifier
                    }
                )
                .padding(vertical = 2.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = date.dayOfMonth.toString(),
                    style = RenewalTheme.typography.rowSubtitle.withTnum().copy(
                        fontWeight = when {
                            selected -> FontWeight.SemiBold
                            isToday -> FontWeight.SemiBold
                            else -> FontWeight.Medium
                        }
                    ),
                    color = content,
                    maxLines = 1,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(2.dp))
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
            }
        }
    }
}

@Composable
private fun RepeatsSection(repeats: List<CalendarOccurrences.ItemMonthSummary>) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        CalendarSectionHeader(title = stringResource(R.string.calendar_repeats_title))
        SurfaceCard(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp)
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
                    style = RenewalTheme.typography.modalBody.withTnum(),
                    color = Stitch.ink,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp)
                )
                if (index != repeats.lastIndex) {
                    HorizontalDivider(color = Stitch.track)
                }
            }
        }
    }
}

@Composable
private fun SelectedDaySection(
    selected: LocalDate,
    today: LocalDate,
    occurrences: List<CalendarOccurrences.Occurrence>,
    bulk: BulkSelectionState,
    shortDayFormatter: DateTimeFormatter,
    onOpenItem: (Long) -> Unit,
    onAdd: () -> Unit,
    onToggleSelection: (Long) -> Unit,
    onStartSelection: (Long) -> Unit,
    onMarkPaid: (CalendarOccurrences.Occurrence) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        SelectedDayHeader(
            selected = selected,
            today = today,
            occurrences = occurrences,
            shortDayFormatter = shortDayFormatter
        )
        if (occurrences.isEmpty()) {
            EmptyDayCard(onAdd = onAdd)
        } else {
            OccurrenceRows(
                occurrences = occurrences,
                today = today,
                bulk = bulk,
                shortDayFormatter = shortDayFormatter,
                showQuickActions = true,
                onOpenItem = onOpenItem,
                onToggleSelection = onToggleSelection,
                onStartSelection = onStartSelection,
                onMarkPaid = onMarkPaid
            )
        }
    }
}

@Composable
private fun SelectedDayHeader(
    selected: LocalDate,
    today: LocalDate,
    occurrences: List<CalendarOccurrences.Occurrence>,
    shortDayFormatter: DateTimeFormatter
) {
    val days = DateUtils.daysUntil(selected, today)
    val dateText = selected.format(shortDayFormatter)
    val titleText = if (selected == today) {
        stringResource(R.string.meta_pair, dateText, stringResource(R.string.today_label))
    } else {
        stringResource(R.string.meta_pair, dateText, relativeLabel(days))
    }
    val dayTotals = occurrences
        .filter { it.item.costMinor > 0L }
        .groupBy { it.item.currencyCode }
        .mapValues { (_, list) -> list.sumOf { it.item.costMinor } }
    val dayTotalText = compactCurrencyTotals(dayTotals)
    val trailingText = when {
        occurrences.isEmpty() -> stringResource(R.string.calendar_no_renewals)
        dayTotalText.isBlank() -> itemsLabel(occurrences.size)
        else -> pluralStringResource(
            R.plurals.home_bills_count,
            occurrences.size,
            occurrences.size,
            dayTotalText
        )
    }
    CalendarSectionHeader(title = titleText, trailing = trailingText)
}

@Composable
private fun CalendarSectionHeader(
    title: String,
    trailing: String? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs)
    ) {
        Text(
            text = title,
            style = RenewalTheme.typography.sectionHeading,
            color = Stitch.ink,
            modifier = Modifier.weight(1f),
            maxLines = 2,
            autoSize = AutoSizePresets.rowTrailing
        )
        if (!trailing.isNullOrEmpty()) {
            Text(
                text = trailing,
                style = RenewalTheme.typography.rowSubtitle.withTnum(),
                color = Stitch.slate,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun OccurrenceRows(
    occurrences: List<CalendarOccurrences.Occurrence>,
    today: LocalDate,
    bulk: BulkSelectionState,
    shortDayFormatter: DateTimeFormatter,
    showQuickActions: Boolean,
    onOpenItem: (Long) -> Unit,
    onToggleSelection: (Long) -> Unit,
    onStartSelection: (Long) -> Unit,
    onMarkPaid: (CalendarOccurrences.Occurrence) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        occurrences.forEachIndexed { index, occurrence ->
            CalendarAgendaRow(
                occurrence = occurrence,
                today = today,
                shortDayFormatter = shortDayFormatter,
                shape = RenewalTheme.shapes.rowShape(index, occurrences.size),
                bulkActive = bulk.active,
                selected = occurrence.item.id in bulk.selectedIds,
                showQuickActions = showQuickActions,
                onOpenItem = onOpenItem,
                onToggleSelection = onToggleSelection,
                onStartSelection = onStartSelection,
                onMarkPaid = { onMarkPaid(occurrence) },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun CalendarAgendaRow(
    occurrence: CalendarOccurrences.Occurrence,
    today: LocalDate,
    shortDayFormatter: DateTimeFormatter,
    shape: Shape,
    bulkActive: Boolean,
    selected: Boolean,
    showQuickActions: Boolean,
    onOpenItem: (Long) -> Unit,
    onToggleSelection: (Long) -> Unit,
    onStartSelection: (Long) -> Unit,
    onMarkPaid: () -> Unit,
    modifier: Modifier = Modifier
) {
    val item = occurrence.item
    val haptics = RenewalTheme.haptics
    val isTrial = item.category == RenewalCategory.TRIAL
    val days = DateUtils.daysUntil(occurrence.date, today)
    val metaLabel = if (isTrial) {
        stringResource(R.string.calendar_free_trial_converts)
    } else {
        categoryLabel(item.category)
    }
    val subtitle = stringResource(R.string.meta_pair, occurrence.date.format(shortDayFormatter), metaLabel)
    val amountText = if (item.costMinor > 0L) {
        MoneyUtils.format(item.costMinor, item.currencyCode)
    } else {
        stringResource(R.string.free_label)
    }
    val badgeText = if (isTrial && days in 0L..2L) {
        stringResource(R.string.home_ends_in_days, days.toInt())
    } else {
        null
    }
    val showQuickStrip = showQuickActions && item.isActive && (days < 0L || isTrial)
    Box(
        modifier = modifier
            .clip(shape)
            .background(if (selected) Stitch.emeraldPill else Stitch.card)
            .border(1.dp, if (selected) Stitch.emerald else Stitch.hairline, shape)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            ListRow(
                title = item.name,
                subtitle = subtitle,
                leadingContent = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (bulkActive) {
                            Checkbox(checked = selected, onCheckedChange = null)
                            Spacer(Modifier.width(Spacing.xxs))
                        }
                        ServiceMonogram(name = item.name, category = item.category, size = 40.dp)
                    }
                },
                trailingContent = {
                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = amountText,
                            style = RenewalTheme.typography.rowAmount,
                            color = Stitch.ink,
                            maxLines = 1
                        )
                        if (badgeText != null) {
                            Spacer(Modifier.height(Spacing.xxs))
                            StitchPill(
                                text = badgeText,
                                container = Stitch.crimsonSolid,
                                content = Stitch.onCrimsonSolid,
                                horizontalPadding = 8.dp,
                                verticalPadding = 2.dp,
                                style = RenewalTheme.typography.microBadge,
                                tabular = true
                            )
                        }
                    }
                },
                selected = selected,
                minHeight = StitchSpacing.rowMinHeight,
                titleStyle = RenewalTheme.typography.rowTitle,
                subtitleStyle = RenewalTheme.typography.rowSubtitle.withTnum(),
                titleMaxLines = Int.MAX_VALUE,
                subtitleMaxLines = Int.MAX_VALUE,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                onClick = {
                    haptics.perform(HapticSemantic.Selection)
                    if (bulkActive) onToggleSelection(item.id) else onOpenItem(item.id)
                },
                onLongClick = { onStartSelection(item.id) }
            )
            if (showQuickStrip) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    UrgencyPill(item)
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
}

@Composable
private fun RestOfMonthSection(
    monthName: String,
    occurrences: List<CalendarOccurrences.Occurrence>,
    today: LocalDate,
    bulk: BulkSelectionState,
    shortDayFormatter: DateTimeFormatter,
    onOpenItem: (Long) -> Unit,
    onToggleSelection: (Long) -> Unit,
    onStartSelection: (Long) -> Unit,
    onMarkPaid: (CalendarOccurrences.Occurrence) -> Unit
) {
    val totals = occurrences
        .filter { it.item.costMinor > 0L }
        .groupBy { it.item.currencyCode }
        .mapValues { (_, list) -> list.sumOf { it.item.costMinor } }
    val totalText = compactCurrencyTotals(totals)
    val count = occurrences.size
    val trailingText = if (totalText.isBlank()) {
        pluralStringResource(R.plurals.calendar_renewals_only, count, count)
    } else {
        pluralStringResource(R.plurals.calendar_renewals_trailing, count, count, totalText)
    }
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        CalendarSectionHeader(
            title = stringResource(R.string.calendar_rest_of_month, monthName),
            trailing = trailingText
        )
        OccurrenceRows(
            occurrences = occurrences,
            today = today,
            bulk = bulk,
            shortDayFormatter = shortDayFormatter,
            showQuickActions = false,
            onOpenItem = onOpenItem,
            onToggleSelection = onToggleSelection,
            onStartSelection = onStartSelection,
            onMarkPaid = onMarkPaid
        )
    }
}

@Composable
private fun EmptyDayCard(onAdd: () -> Unit) {
    SurfaceCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = stringResource(R.string.calendar_clear_day),
                    style = RenewalTheme.typography.rowTitle,
                    color = Stitch.ink
                )
                Text(
                    text = stringResource(R.string.calendar_empty_day),
                    style = RenewalTheme.typography.rowMetaBadge,
                    color = Stitch.slate
                )
            }
            Box(
                modifier = Modifier
                    .clip(RenewalTheme.shapes.pillShape)
                    .background(Stitch.emeraldPill)
                    .clickable(role = Role.Button, onClick = onAdd)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.calendar_add_pill),
                    style = RenewalTheme.typography.pillText,
                    color = Stitch.emeraldInk,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun CalendarFooter(onOpenInsights: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Ms.Info,
            contentDescription = null,
            tint = Stitch.slate,
            modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.width(Spacing.xs))
        Text(
            text = stringResource(R.string.calendar_no_paid),
            style = RenewalTheme.typography.rowMetaBadge,
            color = Stitch.slate,
            modifier = Modifier.weight(1f)
        )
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
    var year by rememberSaveable(initial) { mutableIntStateOf(initial.year) }
    val monthShort = rememberDateFormatter("MMM")
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RenewalTheme.shapes.shape,
        containerColor = Stitch.card,
        title = {
            Text(
                text = stringResource(R.string.calendar_month_picker),
                style = RenewalTheme.typography.modalTitle,
                color = Stitch.ink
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
                        icon = Ms.ChevronLeft,
                        contentDescription = stringResource(R.string.calendar_prev_year),
                        onClick = { year -= 1 },
                        style = AppIconButtonStyle.TONAL
                    )
                    Text(
                        text = year.toString(),
                        style = RenewalTheme.typography.rowTitle.withTnum(),
                        color = Stitch.ink,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                    AppIconButton(
                        icon = Ms.ChevronRight,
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
