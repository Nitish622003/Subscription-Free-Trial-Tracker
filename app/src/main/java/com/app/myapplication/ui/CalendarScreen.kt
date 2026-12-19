package com.app.myapplication.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.app.myapplication.R
import com.app.myapplication.domain.CalendarOccurrences
import com.app.myapplication.domain.DateUtils
import com.app.myapplication.domain.MoneyUtils
import com.app.myapplication.ui.theme.AppCardShapes
import com.app.myapplication.ui.theme.AppSpacing
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun CalendarScreen(vm: AppViewModel, onOpen: (Long) -> Unit, onOpenInsights: () -> Unit = {}) {
    val items by vm.items.collectAsState()
    var monthEpochDay by rememberSaveable { mutableStateOf(LocalDate.now().withDayOfMonth(1).toEpochDay()) }
    var selectedEpochDay by rememberSaveable { mutableStateOf(LocalDate.now().toEpochDay()) }
    val month = YearMonth.from(LocalDate.ofEpochDay(monthEpochDay))
    val calendarMonthFmt = rememberDateFormatter("MMMM yyyy")
    // Fraction through the displayed month, used as a subtle progress hint in the header.
    val monthProgress = androidx.compose.runtime.remember(month) {
        ((month.lengthOfMonth().toFloat()) / 31f).coerceIn(0.35f, 1f)
    }
    val selected = LocalDate.ofEpochDay(selectedEpochDay)
    val today = remember { LocalDate.now() }
    val summary = remember(items, month) { CalendarOccurrences.summarize(items, month) }
    val haptics = LocalHapticFeedback.current
    val dowLabels = listOf(
        stringResource(R.string.calendar_dow_mon),
        stringResource(R.string.calendar_dow_tue),
        stringResource(R.string.calendar_dow_wed),
        stringResource(R.string.calendar_dow_thu),
        stringResource(R.string.calendar_dow_fri),
        stringResource(R.string.calendar_dow_sat),
        stringResource(R.string.calendar_dow_sun)
    )
    val selectedOccurrences = summary.byDay[selected].orEmpty()
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(start = AppSpacing.screen, end = AppSpacing.screen, top = AppSpacing.md, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(AppSpacing.md)
    ) {
        item {
            Column {
                Text(stringResource(R.string.calendar_title), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                Text(stringResource(R.string.calendar_paused_note), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(14.dp))
                Surface(
                    Modifier.fillMaxWidth().softCard()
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
                        },
                    shape = AppCardShapes.elevated,
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Column(Modifier.padding(horizontal = 14.dp, vertical = 14.dp)) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = AppCardShapes.card,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(onClick = { haptics.performHapticFeedback(HapticFeedbackType.LongPress); monthEpochDay = month.minusMonths(1).atDay(1).toEpochDay() }) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.calendar_prev_month))
                                }
                                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(month.atDay(1).format(calendarMonthFmt), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                    val totalsText = compactCurrencyTotals(summary.totalMinorByCurrency)
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        if (totalsText.isBlank()) stringResource(R.string.calendar_no_paid) else stringResource(R.string.calendar_month_total, totalsText),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { haptics.performHapticFeedback(HapticFeedbackType.LongPress); monthEpochDay = month.plusMonths(1).atDay(1).toEpochDay() }) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = stringResource(R.string.calendar_next_month))
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                Modifier.weight(1f).height(3.dp).clip(AppCardShapes.pill).background(MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                Box(
                                    Modifier.fillMaxWidth(monthProgress).height(3.dp).clip(AppCardShapes.pill).background(MaterialTheme.colorScheme.primary)
                                )
                            }
                            Spacer(Modifier.size(10.dp))
                            TextButtonCalendarToday(onToday = { haptics.performHapticFeedback(HapticFeedbackType.LongPress); monthEpochDay = today.withDayOfMonth(1).toEpochDay(); selectedEpochDay = today.toEpochDay() })
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(Modifier.fillMaxWidth()) {
                            dowLabels.forEach { label ->
                                Text(
                                    label.uppercase(),
                                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = androidx.compose.ui.unit.TextUnit(0.8f, androidx.compose.ui.unit.TextUnitType.Sp)),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f),
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        val firstDow = month.atDay(1).dayOfWeek
                        val leadingBlanks = firstDow.value - DayOfWeek.MONDAY.value
                        val cells = leadingBlanks + month.lengthOfMonth()
                        val rows = (cells + 6) / 7
                        for (r in 0 until rows) {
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
                                            onClick = { haptics.performHapticFeedback(HapticFeedbackType.LongPress); selectedEpochDay = date.toEpochDay() },
                                            modifier = Modifier.weight(1f)
                                        )
                                    } else {
                                        Spacer(Modifier.weight(1f).aspectRatio(1f))
                                    }
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(7.dp).clip(AppCardShapes.pill).background(MaterialTheme.colorScheme.primary))
                            Spacer(Modifier.size(6.dp))
                            Box(Modifier.size(7.dp).clip(AppCardShapes.pill).background(MaterialTheme.colorScheme.error))
                            Spacer(Modifier.size(6.dp))
                            Text(stringResource(R.string.calendar_urgent_dot), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
        if (summary.repeats.isNotEmpty()) {
            item {
                Column {
                    SectionHeader(stringResource(R.string.calendar_repeats_title))
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f), AppCardShapes.card),
                        shape = AppCardShapes.card,
                        color = MaterialTheme.colorScheme.surface
                    ) {
                        Column(Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                            summary.repeats.forEachIndexed { idx, repeat ->
                                val totalText = if (repeat.totalMinor > 0L) {
                                    MoneyUtils.format(repeat.totalMinor, repeat.item.currencyCode)
                                } else {
                                    stringResource(R.string.free_label)
                                }
                                Row(
                                    Modifier.fillMaxWidth().padding(vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        stringResource(R.string.calendar_repeat_row, repeat.item.name, repeat.count, totalText),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (idx != summary.repeats.lastIndex) {
                                    androidx.compose.material3.HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                                }
                            }
                        }
                    }
                }
            }
        }
        item {
            Column {
                SectionHeader(stringResource(R.string.calendar_day_selected))
                Spacer(Modifier.height(AppSpacing.sm))
                val dayTotal = selectedOccurrences.filter { it.item.costMinor > 0L }.groupBy { it.item.currencyCode }.mapValues { (_, list) -> list.sumOf { it.item.costMinor } }
                val dayTotalText = compactCurrencyTotals(dayTotal)
                Text(selected.format(DateFmt) + if (dayTotalText.isNotBlank()) " · " + dayTotalText else "", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(AppSpacing.sm))
                if (selectedOccurrences.isEmpty()) {
                    Surface(
                        Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f), AppCardShapes.card),
                        shape = AppCardShapes.card,
                        color = MaterialTheme.colorScheme.surface
                    ) {
                        Text(stringResource(R.string.calendar_empty_day), Modifier.padding(AppSpacing.lg), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        if (selectedOccurrences.isNotEmpty()) {
            items(selectedOccurrences, key = { it.date.toEpochDay().toString() + "-" + it.item.id }) { occ ->
                RenewalCard(occ.item, onClick = { onOpen(occ.item.id) }, onMarkPaid = { vm.markPaid(occ.item) })
            }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Info, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(8.dp))
                Text(stringResource(R.string.calendar_no_paid), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                androidx.compose.material3.TextButton(onClick = onOpenInsights, modifier = Modifier.height(48.dp)) {
                    Text(stringResource(R.string.insights_route), style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun TextButtonCalendarToday(onToday: () -> Unit) {
    Surface(
        onClick = onToday,
        shape = AppCardShapes.pill,
        color = MaterialTheme.colorScheme.primaryContainer
    ) {
        Text(
            stringResource(R.string.calendar_today),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun CalendarDayCell(date: LocalDate, today: LocalDate, selected: Boolean, occurrences: List<CalendarOccurrences.Occurrence>, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val isToday = date == today
    val hasAny = occurrences.isNotEmpty()
    val hasUrgent = occurrences.any { it.item.isActive && DateUtils.daysUntil(it.date, today) in 0..2 }
    val interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(targetValue = if (isPressed) 0.90f else 1f, animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow), label = "dayPress")
    val dayTotal = occurrences.filter { it.item.costMinor > 0L }.sumOf { it.item.costMinor }
    val currency = occurrences.firstOrNull()?.item?.currencyCode
    val desc = buildString {
        append(date.format(DateFmt))
        if (occurrences.isNotEmpty()) append(", ").append(occurrences.size).append(" ")
        if (dayTotal > 0L && currency != null) append(MoneyUtils.format(dayTotal, currency))
        if (hasUrgent) append(", ").append("Due soon")
    }
    val bg = when {
        selected -> scheme.primary
        isToday -> scheme.primaryContainer.copy(alpha = 0.6f)
        else -> androidx.compose.ui.graphics.Color.Transparent
    }
    val fg = when {
        selected -> scheme.onPrimary
        isToday -> scheme.onPrimaryContainer
        else -> scheme.onSurface
    }
    val cellBorder = when {
        isToday && !selected -> scheme.primary.copy(alpha = 0.7f)
        else -> androidx.compose.ui.graphics.Color.Transparent
    }
    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        modifier = modifier
            .aspectRatio(1f)
            .padding(2.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .border(1.25.dp, cellBorder, AppCardShapes.button)
            .semantics { contentDescription = desc; role = Role.Button; this.selected = selected },
        shape = AppCardShapes.button,
        color = bg
    ) {
        Box(contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(date.dayOfMonth.toString(), style = MaterialTheme.typography.bodyMedium, fontWeight = if (selected || isToday) FontWeight.Bold else FontWeight.Medium, color = fg)
                Spacer(Modifier.height(3.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    if (hasUrgent) {
                        Box(Modifier.size(6.dp).clip(AppCardShapes.pill).background(if (selected) scheme.onPrimary else scheme.error))
                    }
                    if (hasAny && !hasUrgent) {
                        Box(Modifier.size(6.dp).clip(AppCardShapes.pill).background(if (selected) scheme.onPrimary.copy(alpha = 0.85f) else scheme.primary))
                    } else if (!hasAny) {
                        Spacer(Modifier.size(6.dp))
                    }
                }
            }
        }
    }
}
