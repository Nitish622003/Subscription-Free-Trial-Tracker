package com.app.myapplication.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.app.myapplication.R
import com.app.myapplication.domain.CalendarOccurrences
import com.app.myapplication.domain.DateUtils
import com.app.myapplication.domain.MoneyUtils
import com.app.myapplication.ui.AppViewModel
import com.app.myapplication.ui.design.components.AppButton
import com.app.myapplication.ui.design.components.AppButtonStyle
import com.app.myapplication.ui.design.components.AppIconButton
import com.app.myapplication.ui.design.components.AppIconButtonStyle
import com.app.myapplication.ui.design.components.SectionTitle
import com.app.myapplication.ui.design.components.compactCurrencyTotals
import com.app.myapplication.ui.design.components.itemsLabel
import com.app.myapplication.ui.design.components.rememberDateFormatter
import com.app.myapplication.ui.design.effects.GlassCard
import com.app.myapplication.ui.design.icons.AppIcons
import com.app.myapplication.ui.design.theme.AppTheme
import com.app.myapplication.ui.design.theme.DenseCardPadding
import com.app.myapplication.ui.design.theme.Layout
import com.app.myapplication.ui.design.theme.dockClearanceWithInsets
import com.app.myapplication.ui.design.theme.Spacing
import com.app.myapplication.ui.design.theme.toColor
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.window.Dialog
import com.app.myapplication.ui.design.components.AppChip
import dev.chrisbanes.haze.HazeState
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

@Composable
fun CalendarScreen(
    vm: AppViewModel,
    onOpenItem: (Long) -> Unit,
    onOpenInsights: () -> Unit,
    hazeState: HazeState? = null
) {
    val items by vm.items.collectAsState()
    var monthEpochDay by rememberSaveable { mutableStateOf(LocalDate.now().withDayOfMonth(1).toEpochDay()) }
    var selectedEpochDay by rememberSaveable { mutableStateOf(LocalDate.now().toEpochDay()) }
    var showMonthPicker by rememberSaveable { mutableStateOf(false) }
    val month = YearMonth.from(LocalDate.ofEpochDay(monthEpochDay))
    val monthFormatter = rememberDateFormatter("MMMM yyyy")
    val dateFormatter = rememberDateFormatter()
    val selected = LocalDate.ofEpochDay(selectedEpochDay)
    val today = remember { LocalDate.now() }
    val summary = remember(items, month) { CalendarOccurrences.summarize(items, month) }
    val haptics = LocalHapticFeedback.current
    val tokens = AppTheme.tokens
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
    val monthProgress = remember(month) {
        (month.lengthOfMonth().toFloat() / 31f).coerceIn(0.35f, 1f)
    }

    Box(modifier = Modifier.fillMaxSize()) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = Spacing.lg,
            end = Spacing.lg,
            top = Spacing.md,
            bottom = dockClearanceWithInsets()
        ),
        verticalArrangement = Arrangement.spacedBy(Spacing.md)
    ) {
        item(key = "header") {
            Column {
                Text(
                    text = stringResource(R.string.calendar_title),
                    style = AppTheme.type.displaySmall,
                    color = tokens.onBackground.toColor()
                )
                Spacer(Modifier.height(Spacing.xxs))
                Text(
                    text = stringResource(R.string.calendar_paused_note),
                    style = AppTheme.type.bodySmall,
                    color = tokens.muted.toColor()
                )
            }
        }
        item(key = "month") {
            GlassCard(
                hazeState = hazeState,
                shape = AppTheme.shapes.xlShape,
                contentPadding = DenseCardPadding
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AppIconButton(
                            icon = AppIcons.ChevronLeft,
                            contentDescription = stringResource(R.string.calendar_prev_month),
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                monthEpochDay = month.minusMonths(1).atDay(1).toEpochDay()
                            },
                            style = AppIconButtonStyle.GHOST
                        )
                        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = month.atDay(1).format(monthFormatter),
                                style = AppTheme.type.titleLarge,
                                color = tokens.onSurface.toColor(),
                                modifier = Modifier
                                    .clip(AppTheme.shapes.mdShape)
                                    .clickable(role = Role.Button) { showMonthPicker = true }
                                    .padding(horizontal = Spacing.sm, vertical = Spacing.xxs)
                            )
                            val totalsText = compactCurrencyTotals(summary.totalMinorByCurrency)
                            Spacer(Modifier.height(Spacing.xxs))
                            Text(
                                text = if (totalsText.isBlank()) {
                                    stringResource(R.string.calendar_no_paid)
                                } else {
                                    stringResource(R.string.calendar_month_total, totalsText)
                                },
                                style = AppTheme.type.bodySmall,
                                color = tokens.muted.toColor(),
                                textAlign = TextAlign.Center
                            )
                        }
                        AppIconButton(
                            icon = AppIcons.ChevronRight,
                            contentDescription = stringResource(R.string.calendar_next_month),
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                monthEpochDay = month.plusMonths(1).atDay(1).toEpochDay()
                            },
                            style = AppIconButtonStyle.GHOST
                        )
                    }
                    Spacer(Modifier.height(Spacing.sm))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .clip(AppTheme.shapes.pill)
                            .background(tokens.surfaceHigh.toColor())
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(monthProgress)
                                .height(3.dp)
                                .clip(AppTheme.shapes.pill)
                                .background(tokens.primary.toColor())
                        )
                    }
                    Spacer(Modifier.height(Spacing.xs))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AppButton(
                            label = stringResource(R.string.calendar_today),
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                monthEpochDay = today.withDayOfMonth(1).toEpochDay()
                                selectedEpochDay = today.toEpochDay()
                            },
                            style = AppButtonStyle.TEXT,
                            compact = true
                        )
                        Spacer(Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(Spacing.xs))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .pointerInput(month) {
                                var accumulated = 0f
                                detectHorizontalDragGestures(
                                    onDragStart = { accumulated = 0f },
                                    onDragEnd = {
                                        val threshold = size.width * 0.25f
                                        if (accumulated <= -threshold) {
                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                            monthEpochDay = month.plusMonths(1).atDay(1).toEpochDay()
                                        } else if (accumulated >= threshold) {
                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                            monthEpochDay = month.minusMonths(1).atDay(1).toEpochDay()
                                        }
                                    }
                                ) { _, dragAmount -> accumulated += dragAmount }
                            }
                    ) {
                        dowLabels.forEach { label ->
                            Text(
                                text = label,
                                style = AppTheme.type.labelMedium,
                                color = tokens.muted.toColor(),
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                    Spacer(Modifier.height(Spacing.xs))
                    val firstDow = month.atDay(1).dayOfWeek
                    val leadingBlanks = firstDow.value - DayOfWeek.MONDAY.value
                    val cells = leadingBlanks + month.lengthOfMonth()
                    val rowCount = (cells + 6) / 7
                    for (r in 0 until rowCount) {
                        Row(Modifier.fillMaxWidth()) {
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
                                        dateFormatter = dateFormatter,
                                        onClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                            selectedEpochDay = date.toEpochDay()
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                } else {
                                    Spacer(Modifier.weight(1f).aspectRatio(1f))
                                }
                            }
                        }
                        Spacer(Modifier.height(Spacing.xxs))
                    }
                    Spacer(Modifier.height(Spacing.xs))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(tokens.error.toColor())
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.calendar_urgent_dot),
                            style = AppTheme.type.bodySmall,
                            color = tokens.muted.toColor()
                        )
                    }
                }
            }
        }
        if (summary.repeats.isNotEmpty()) {
            item(key = "repeats") {
                Column {
                    SectionTitle(title = stringResource(R.string.calendar_repeats_title))
                    Spacer(Modifier.height(Spacing.xs))
                    GlassCard(hazeState = null, shape = AppTheme.shapes.lgShape) {
                        summary.repeats.forEach { repeat ->
                            val totalText = if (repeat.totalMinor > 0L) {
                                MoneyUtils.format(repeat.totalMinor, repeat.item.currencyCode)
                            } else {
                                stringResource(R.string.free_label)
                            }
                            Text(
                                text = stringResource(R.string.calendar_repeat_row, repeat.item.name, repeat.count, totalText),
                                style = AppTheme.type.bodyMedium,
                                color = tokens.onSurface.toColor(),
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }
        item(key = "day-header") {
            val dayTotal = selectedOccurrences
                .filter { it.item.costMinor > 0L }
                .groupBy { it.item.currencyCode }
                .mapValues { (_, list) -> list.sumOf { it.item.costMinor } }
            val dayTotalText = compactCurrencyTotals(dayTotal)
            Column(modifier = Modifier.padding(top = Spacing.xs)) {
                SectionTitle(title = stringResource(R.string.calendar_day_selected))
                Spacer(Modifier.height(Spacing.xs))
                Text(
                    text = selected.format(dateFormatter) + if (dayTotalText.isNotBlank()) " \u00B7 " + dayTotalText else "",
                    style = AppTheme.type.titleSmall,
                    color = tokens.onSurface.toColor()
                )
            }
        }
        if (selectedOccurrences.isEmpty()) {
            item(key = "day-empty") {
                GlassCard(hazeState = null, modifier = Modifier.fillMaxWidth(), shape = AppTheme.shapes.lgShape) {
                    Text(
                        text = stringResource(R.string.calendar_empty_day),
                        style = AppTheme.type.bodyMedium,
                        color = tokens.muted.toColor()
                    )
                }
            }
        } else {
            items(
                selectedOccurrences,
                key = { it.date.toEpochDay().toString() + "-" + it.item.id }
            ) { occ ->
                RenewalListCard(
                    item = occ.item,
                    onClick = {
                        if (bulk.active) bulk.toggle(occ.item.id) else onOpenItem(occ.item.id)
                    },
                    onMarkPaid = if (bulk.active) null else {
                        { vm.markPaid(occ.item) }
                    },
                    selected = occ.item.id in bulk.selectedIds,
                    selectionMode = bulk.active,
                    onLongClick = { bulk.start(occ.item.id) }
                )
            }
        }
        item(key = "footer") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = AppIcons.Info,
                    contentDescription = null,
                    tint = tokens.muted.toColor(),
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.size(8.dp))
                Text(
                    text = stringResource(R.string.calendar_no_paid),
                    style = AppTheme.type.bodySmall,
                    color = tokens.muted.toColor(),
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
    }
    BulkSelectionBar(
        vm = vm,
        items = items,
        selectableIds = bulkSelectableIds,
        state = bulk,
        modifier = Modifier
            .align(Alignment.TopCenter)
            .statusBarsPadding()
            .padding(horizontal = Spacing.lg, vertical = Spacing.xs)
    )
    }
    if (showMonthPicker) {
        MonthPickerDialog(
            initial = month,
            onDismiss = { showMonthPicker = false },
            onSelect = { picked ->
                monthEpochDay = picked.atDay(1).toEpochDay()
                showMonthPicker = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MonthPickerDialog(
    initial: YearMonth,
    onDismiss: () -> Unit,
    onSelect: (YearMonth) -> Unit
) {
    val tokens = AppTheme.tokens
    var year by rememberSaveable(initial) { mutableIntStateOf(initial.year) }
    val monthShort = rememberDateFormatter("MMM")
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(AppTheme.shapes.xlShape)
                .background(tokens.surface.toColor())
                .border(1.dp, tokens.outlineSoft.toColor(), AppTheme.shapes.xlShape)
                .padding(Spacing.lg)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AppIconButton(
                    icon = AppIcons.ChevronLeft,
                    contentDescription = stringResource(R.string.calendar_prev_year),
                    onClick = { year -= 1 },
                    style = AppIconButtonStyle.GHOST
                )
                Text(
                    text = year.toString(),
                    style = AppTheme.type.titleLarge,
                    color = tokens.onSurface.toColor(),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
                AppIconButton(
                    icon = AppIcons.ChevronRight,
                    contentDescription = stringResource(R.string.calendar_next_year),
                    onClick = { year += 1 },
                    style = AppIconButtonStyle.GHOST
                )
            }
            Spacer(Modifier.height(Spacing.sm))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                verticalArrangement = Arrangement.spacedBy(Spacing.xs)
            ) {
                (1..12).forEach { monthNumber ->
                    val candidate = YearMonth.of(year, monthNumber)
                    AppChip(
                        label = candidate.atDay(1).format(monthShort),
                        selected = candidate == initial,
                        onClick = { onSelect(candidate) }
                    )
                }
            }
            Spacer(Modifier.height(Spacing.md))
            AppButton(
                label = stringResource(R.string.cancel_label),
                onClick = onDismiss,
                style = AppButtonStyle.OUTLINE,
                modifier = Modifier.fillMaxWidth()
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
    dateFormatter: java.time.format.DateTimeFormatter,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = AppTheme.tokens
    val isToday = date == today
    val hasAny = occurrences.isNotEmpty()
    val hasUrgent = occurrences.any { it.item.isActive && DateUtils.daysUntil(it.date, today) in 0..2 }
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val reduced = AppTheme.reducedMotion
    val scale by animateFloatAsState(
        targetValue = if (isPressed && !reduced) 0.92f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "dayPress"
    )
    val dayTotal = occurrences.filter { it.item.costMinor > 0L }.sumOf { it.item.costMinor }
    val currency = occurrences.firstOrNull()?.item?.currencyCode
    val urgentLegend = stringResource(R.string.calendar_urgent_dot)
    val description = buildString {
        append(date.format(dateFormatter))
        if (occurrences.isNotEmpty()) {
            append(", ")
            append(itemsLabel(occurrences.size))
        }
        if (dayTotal > 0L && currency != null) {
            append(", ")
            append(MoneyUtils.format(dayTotal, currency))
        }
        if (hasUrgent) {
            append(", ")
            append(urgentLegend)
        }
    }
    val background = when {
        selected -> tokens.primary.toColor()
        isToday -> tokens.primaryContainer.toColor()
        else -> Color.Transparent
    }
    val foreground = when {
        selected -> tokens.onPrimary.toColor()
        isToday -> tokens.onPrimaryContainer.toColor()
        else -> tokens.onSurface.toColor()
    }
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = false, color = tokens.primary.toColor()),
                role = Role.Button,
                onClickLabel = description,
                onClick = onClick
            )
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center
    ) {
        // One perfectly round face per day: a single fill circle, with a same-size
        // ring for today, so the selected/today highlight never looks like a lopsided
        // rounded rectangle as the row width changes.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(2.dp)
                .clip(CircleShape)
                .background(background)
                .then(
                    if (isToday && !selected) {
                        Modifier.border(1.5.dp, tokens.primary.toColor(), CircleShape)
                    } else {
                        Modifier
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            // Number and dot share one centred column with a constant-height dot slot
            // (present even on days without a dot), so every date sits at the same height
            // and the dot always has clear space below the digits - it can neither collide
            // with wide two-digit dates nor shift single-digit ones.
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = date.dayOfMonth.toString(),
                    style = AppTheme.type.bodyMedium.copy(lineHeight = 17.sp),
                    fontWeight = if (selected || isToday) FontWeight.Bold else FontWeight.Medium,
                    color = foreground,
                    maxLines = 1,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(2.dp))
                Box(
                    modifier = Modifier.height(5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (hasUrgent) {
                        Box(
                            Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(if (selected) tokens.onPrimary.toColor() else tokens.error.toColor())
                        )
                    } else if (hasAny) {
                        Box(
                            Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(if (selected) tokens.onPrimary.toColor().copy(alpha = 0.9f) else tokens.primary.toColor())
                        )
                    }
                }
            }
        }
    }
}
