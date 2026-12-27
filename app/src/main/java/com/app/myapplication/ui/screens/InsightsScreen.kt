package com.app.myapplication.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.app.myapplication.R
import com.app.myapplication.data.PaymentRecord
import com.app.myapplication.data.RenewalItem
import com.app.myapplication.domain.AnnualReport
import com.app.myapplication.domain.BudgetGuardrail
import com.app.myapplication.domain.BudgetStatus
import com.app.myapplication.domain.CalendarOccurrences
import com.app.myapplication.domain.CancellationSavings
import com.app.myapplication.domain.ExcelExport
import com.app.myapplication.domain.MoneyUtils
import com.app.myapplication.domain.PriceChange
import com.app.myapplication.domain.RenewalCategory
import com.app.myapplication.domain.ShareReport
import com.app.myapplication.domain.SpendCalculator
import com.app.myapplication.domain.TrialGuard
import com.app.myapplication.ui.AppViewModel
import com.app.myapplication.ui.UiMessage
import com.app.myapplication.ui.components.AmberPill
import com.app.myapplication.ui.components.AppButton
import com.app.myapplication.ui.components.AppButtonStyle
import com.app.myapplication.ui.components.AppCard
import com.app.myapplication.ui.components.CircleIconButton
import com.app.myapplication.ui.components.MetalPassCard
import com.app.myapplication.ui.components.Ms
import com.app.myapplication.ui.components.ServiceMonogram
import com.app.myapplication.ui.components.SolidCrimsonPill
import com.app.myapplication.ui.components.Stitch
import com.app.myapplication.ui.components.StitchBody
import com.app.myapplication.ui.components.StitchButton
import com.app.myapplication.ui.components.StitchButtonKind
import com.app.myapplication.ui.components.StitchSheet
import com.app.myapplication.ui.components.UnusedCheckDialog
import com.app.myapplication.ui.components.formatShortDate
import com.app.myapplication.ui.components.stitchDockPadding
import com.app.myapplication.ui.components.HeroRingDecoration
import com.app.myapplication.ui.components.AppIcons
import com.app.myapplication.ui.components.AppSegmentedControl
import com.app.myapplication.ui.components.AppTopBar
import com.app.myapplication.ui.components.BarDatum
import com.app.myapplication.ui.components.BudgetGauge
import com.app.myapplication.ui.components.CategoryDonutChart
import com.app.myapplication.ui.components.CategorySpendRow
import com.app.myapplication.ui.components.DonutSlice
import com.app.myapplication.ui.components.ForecastChart
import com.app.myapplication.ui.components.ForecastSeries
import com.app.myapplication.ui.components.IconTile
import com.app.myapplication.ui.components.MonthlyBarsChart
import com.app.myapplication.ui.components.SectionTitle
import com.app.myapplication.ui.components.TrendPoint
import com.app.myapplication.ui.components.buildForecastBuckets
import com.app.myapplication.ui.components.categoryIcon
import com.app.myapplication.ui.components.categoryLabel
import com.app.myapplication.ui.components.chargesLabel
import com.app.myapplication.ui.components.compactCurrencyTotals
import com.app.myapplication.ui.components.daysLabel
import com.app.myapplication.ui.components.rememberDateFormatter
import com.app.myapplication.ui.theme.AutoSizePresets
import com.app.myapplication.ui.theme.Layout
import com.app.myapplication.ui.theme.RenewalTheme
import com.app.myapplication.ui.theme.Spacing
import com.app.myapplication.ui.theme.ensureContrast
import com.app.myapplication.ui.theme.toColor
import com.app.myapplication.ui.theme.withTnum
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

private val forecastWindows = listOf(
    30 to R.string.forecast_next_30,
    90 to R.string.forecast_next_90,
    180 to R.string.forecast_next_180,
    365 to R.string.forecast_next_365
)

@Composable
fun InsightsScreen(
    vm: AppViewModel,
    onOpenItem: (Long) -> Unit,
    onOpenSettings: (() -> Unit)? = null,
    onBack: (() -> Unit)? = null,
) {
    val items by vm.items.collectAsStateWithLifecycle()
    var days by rememberSaveable { mutableIntStateOf(90) }
    val scheme = MaterialTheme.colorScheme
    val context = LocalContext.current
    val windowLabelRes = forecastWindows.firstOrNull { it.first == days }?.second ?: R.string.forecast_title

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Stitch.canvas)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Layout.edge)
            .padding(
                top = if (onBack != null) Spacing.xs else Spacing.sm,
                bottom = 112.dp
            ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
      Column(
        modifier = Modifier
            .widthIn(max = 412.dp)
            .fillMaxWidth()
      ) {
        if (onBack != null) {
            AppTopBar(
                modifier = Modifier.fillMaxWidth(),
                title = stringResource(R.string.insights_title),
                onBack = onBack,
                backContentDescription = stringResource(R.string.back_label)
            )
        } else {
            val shareSubject = stringResource(R.string.share_report_title)
            val shareChooser = stringResource(R.string.share_chooser_title)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.insights_title),
                    style = RenewalTheme.typography.screenTitle,
                    color = Stitch.ink
                )
                CircleIconButton(
                    icon = Ms.IosShare,
                    contentDescription = stringResource(R.string.share_action),
                    onClick = {
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, shareSubject)
                            putExtra(Intent.EXTRA_TEXT, ShareReport.build(items))
                        }
                        runCatching {
                            context.startActivity(Intent.createChooser(intent, shareChooser))
                        }
                    }
                )
            }
        }
        Spacer(Modifier.height(Spacing.md))
        val windowOptions = listOf(
            stringResource(R.string.insights_range_1m),
            stringResource(R.string.insights_range_6m),
            stringResource(R.string.insights_range_1y),
            stringResource(R.string.insights_range_all)
        )
        val selectedIndex = forecastWindows.indexOfFirst { it.first == days }.coerceAtLeast(0)
        AppSegmentedControl(
            options = windowOptions,
            selectedIndex = selectedIndex,
            onSelect = { index ->
                forecastWindows.getOrNull(index)?.let { days = it.first }
            },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(Spacing.md))
        ForecastSection(vm = vm, items = items, days = days, rangeIndex = selectedIndex)
        Spacer(Modifier.height(20.dp))
        CategoryBreakdownSection(items = items, days = days)
        Spacer(Modifier.height(20.dp))
        TrialGuardSection(vm = vm, onOpenItem = onOpenItem)
        Spacer(Modifier.height(20.dp))
        MonthlyExpenseSection(vm = vm, items = items, days = days)
        Spacer(Modifier.height(20.dp))
        UpcomingByCategorySection(items = items)
        Spacer(Modifier.height(20.dp))
        UnusedSubscriptionsSection(vm = vm)
      }
    }
}

private fun paymentDate(record: PaymentRecord): LocalDate =
    if (record.dueEpochDay > 0L) {
        LocalDate.ofEpochDay(record.dueEpochDay)
    } else {
        Instant.ofEpochMilli(record.paidAtEpochMs)
            .atZone(ZoneId.systemDefault())
            .toLocalDate()
    }

private fun weekIndexOfDay(dayOfMonth: Int): Int = when {
    dayOfMonth <= 7 -> 0
    dayOfMonth <= 14 -> 1
    dayOfMonth <= 21 -> 2
    else -> 3
}

private fun monthSpendMinor(
    month: YearMonth,
    currency: String,
    payments: List<PaymentRecord>,
    items: List<RenewalItem>,
    today: LocalDate
): Long {
    val currentMonth = YearMonth.from(today)
    val paid = payments.filter { it.currencyCode == currency && YearMonth.from(paymentDate(it)) == month }
        .sumOf { it.amountMinor }
    val scheduled = when {
        month.isBefore(currentMonth) -> 0L
        month == currentMonth -> CalendarOccurrences.occurrencesInMonth(items, month)
            .filter { !it.date.isBefore(today) && it.item.currencyCode == currency && it.item.costMinor > 0L }
            .sumOf { it.item.costMinor }
        else -> CalendarOccurrences.occurrencesInMonth(items, month)
            .filter { it.item.currencyCode == currency && it.item.costMinor > 0L }
            .sumOf { it.item.costMinor }
    }
    return paid + scheduled
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ForecastSection(vm: AppViewModel, items: List<RenewalItem>, days: Int, rangeIndex: Int) {
    val budgetMinor by vm.settings.monthlyBudgetMinor.collectAsStateWithLifecycle(initialValue = 0L)
    val payments by vm.payments.collectAsStateWithLifecycle()
    val forecast = BudgetGuardrail.forecast(items, days = days)
    val today = remember { LocalDate.now() }
    val currency = forecast?.currencyCode
        ?: payments.firstOrNull()?.currencyCode?.takeIf { it.isNotBlank() }
        ?: MoneyUtils.defaultCurrencyCode()
    if ((forecast == null || forecast.eventCount == 0) && payments.none { it.currencyCode == currency }) {
        AppCard(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = stringResource(
                    if (payments.isEmpty()) R.string.insights_no_history else R.string.forecast_empty_window
                ),
                style = RenewalTheme.typography.modalBody,
                color = Stitch.slate
            )
        }
        return
    }
    val buckets = remember(items, days, currency, today) {
        buildForecastBuckets(items, currency, days, today)
    }
    val chargeCountText = chargesLabel(forecast?.eventCount ?: 0)
    val monthLong = rememberDateFormatter("MMMM")
    val monthShort = rememberDateFormatter("MMM")
    // Effective monthly recurring spend (annual amortised monthly; one-off trials excluded).
    val monthlyBase = remember(items, currency) {
        items.filter { it.isActive && it.currencyCode == currency && it.costMinor > 0L }
            .sumOf { SpendCalculator.monthlyEquivalent(it) }
    }
    val currentMonth = YearMonth.from(today)
    val firstX = when (rangeIndex) { 0 -> 24f; 2 -> 14f; 3 -> 14f; else -> 20f }
    val lastX = 300f
    val hasHistoryInCurrency = remember(payments, currency) {
        payments.any { it.currencyCode == currency }
    }
    val points: List<TrendPoint> = if (rangeIndex == 0) {
        val weeklyAmounts = LongArray(4) { weekIdx ->
            val paid = payments.filter { it.currencyCode == currency }
                .filter {
                    val d = paymentDate(it)
                    YearMonth.from(d) == currentMonth && weekIndexOfDay(d.dayOfMonth) == weekIdx
                }
                .sumOf { it.amountMinor }
            val upcoming = CalendarOccurrences.occurrencesInMonth(items, currentMonth)
                .filter {
                    !it.date.isBefore(today) &&
                        it.item.currencyCode == currency &&
                        it.item.costMinor > 0L &&
                        weekIndexOfDay(it.date.dayOfMonth) == weekIdx
                }
                .sumOf { it.item.costMinor }
            paid + upcoming
        }
        val cumulative = LongArray(4)
        var running = 0L
        for (i in 0 until 4) {
            running += weeklyAmounts[i]
            cumulative[i] = running
        }
        val monthTotal = cumulative.lastOrNull() ?: 0L
        val weekMax = maxOf(monthTotal.toFloat(), budgetMinor.toFloat(), 1f)
        (0 until 4).map { index ->
            val amount = cumulative[index]
            val x = firstX + (lastX - firstX) * index / 3f
            val t = (amount.toFloat() / weekMax).coerceIn(0f, 1f)
            val y = 92f - t * 68f
            val delta = if (monthTotal > 0L) {
                val pct = ((amount * 100.0) / monthTotal).roundToInt()
                stringResource(
                    R.string.insights_trend_week_share,
                    pct,
                    monthShort.format(currentMonth.atDay(1))
                )
            } else {
                stringResource(R.string.insights_trend_baseline)
            }
            TrendPoint(
                key = "W${index + 1}",
                short = "W${index + 1}",
                full = stringResource(R.string.insights_trend_week_full, index + 1),
                amountMinor = amount,
                delta = delta,
                x = x,
                y = y
            )
        }
    } else {
        val months = when (rangeIndex) {
            1 -> (5 downTo 0).map { currentMonth.minusMonths(it.toLong()) }
            2 -> (11 downTo 0).map { currentMonth.minusMonths(it.toLong()) }
            else -> {
                val earliest = payments.filter { it.currencyCode == currency }
                    .minOfOrNull { YearMonth.from(paymentDate(it)) }
                val span = if (earliest != null) {
                    ChronoUnit.MONTHS.between(earliest, currentMonth).toInt().coerceIn(5, 11)
                } else {
                    11
                }
                (span downTo 0).map { currentMonth.minusMonths(it.toLong()) }
            }
        }
        val monthlyAmounts = months.map { month ->
            monthSpendMinor(month, currency, payments, items, today)
        }
        val rawMin = (monthlyAmounts.minOrNull() ?: 0L).toFloat()
        val rawMax = maxOf(monthlyAmounts.maxOrNull() ?: 0L, budgetMinor, 1L).toFloat()
        val floorVal = if (rawMax <= 1f) 0f else (rawMin * 0.85f).coerceAtMost(rawMax * 0.75f)
        val span = (rawMax - floorVal).coerceAtLeast(1f)
        val divisor = (months.size - 1).coerceAtLeast(1).toFloat()
        months.mapIndexed { index, month ->
            val amount = monthlyAmounts[index]
            val x = firstX + (lastX - firstX) * index / divisor
            val t = ((amount - floorVal) / span).coerceIn(0f, 1f)
            val y = 90f - t * 68f
            val prev = monthlyAmounts.getOrNull(index - 1)
            val delta = if (prev == null || prev <= 0L) {
                stringResource(R.string.insights_trend_baseline)
            } else {
                val tenths = ((amount - prev) * 1000.0 / prev).roundToInt()
                val sign = if (tenths >= 0) "+" else "-"
                val abs = kotlin.math.abs(tenths)
                val pct = "$sign${abs / 10}.${abs % 10}"
                val prevLabel = months[index - 1].atDay(1).format(monthShort)
                stringResource(R.string.insights_trend_delta, pct, prevLabel)
            }
            val shortLabel = month.atDay(1).format(monthShort)
            TrendPoint(
                key = shortLabel,
                short = if (months.size > 6) shortLabel.take(1) else shortLabel,
                full = stringResource(R.string.insights_recurring_spend_label, month.atDay(1).format(monthLong)),
                amountMinor = amount,
                delta = delta,
                x = x,
                y = y
            )
        }
    }
    var selected by remember(rangeIndex, points) { mutableIntStateOf(points.lastIndex.coerceAtLeast(0)) }
    val active = points.getOrNull(selected) ?: points.lastOrNull()
    val amountText = active?.let { MoneyUtils.format(it.amountMinor, currency) }
        ?: MoneyUtils.format(forecast?.totalMinor ?: 0L, currency)
    val yearlyText = MoneyUtils.format(monthlyBase * 12L, currency)
    val series = RenewalCategory.entries.mapNotNull { category ->
        val values = buildForecastBuckets(items.filter { it.category == category }, currency, days, today)
            .map { it.amountMinor }
        if (values.all { it <= 0L }) null else ForecastSeries(
            category.label,
            ensureContrast(
                RenewalTheme.colors.onSurfaceVariant,
                RenewalTheme.colors.surface,
                3f
            ).toColor(),
            values
        )
    }
    AppCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(20.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = active?.full ?: stringResource(R.string.insights_recurring_spend_label, today.format(monthLong)),
                    style = RenewalTheme.typography.rowSubtitle,
                    color = Stitch.slate,
                    modifier = Modifier.weight(1f),
                    maxLines = 2
                )
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Stitch.canvas)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = active?.delta ?: stringResource(R.string.insights_trend_baseline),
                        style = RenewalTheme.typography.pillText.withTnum(),
                        color = Stitch.ink,
                        maxLines = 1
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val parts = amountText.split('.')
                val whole = parts.firstOrNull().orEmpty()
                val decimal = parts.getOrNull(1)
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = buildAnnotatedString {
                            append(whole)
                            if (!decimal.isNullOrEmpty()) {
                                withStyle(
                                    SpanStyle(
                                        fontSize = RenewalTheme.typography.heroFigureDecimal.fontSize,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Stitch.ink.copy(alpha = 0.72f)
                                    )
                                ) {
                                    append(".$decimal")
                                }
                            }
                        },
                        style = RenewalTheme.typography.heroFigureWhole,
                        color = Stitch.ink,
                        maxLines = 1
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.stats_per_month_short),
                        style = RenewalTheme.typography.modalBody.copy(fontWeight = FontWeight.Medium),
                        color = Stitch.slate,
                        modifier = Modifier.padding(bottom = 3.dp)
                    )
                }
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Stitch.emeraldPill)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.insights_yearly_pill_year, today.year, yearlyText),
                            style = RenewalTheme.typography.pillText.withTnum(),
                            color = Stitch.emeraldInk,
                            maxLines = 1
                        )
                    }
                    if (budgetMinor > 0L) {
                        Text(
                            text = stringResource(R.string.insights_monthly_cap_value, MoneyUtils.format(budgetMinor, currency)),
                            style = RenewalTheme.typography.rowMetaBadge,
                            color = Stitch.slate,
                            maxLines = 1,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                    }
                }
            }
            if (!hasHistoryInCurrency) {
                Text(
                    text = stringResource(R.string.insights_no_history),
                    style = RenewalTheme.typography.rowMetaBadge,
                    color = Stitch.slate
                )
            }
            if (points.isNotEmpty()) {
                val capDisplay = if (budgetMinor > 0L) {
                    stringResource(R.string.insights_budget_cap_label, MoneyUtils.format(budgetMinor, currency))
                } else {
                    ""
                }
                ForecastChart(
                    buckets = buckets,
                    modifier = Modifier.fillMaxWidth(),
                    height = 116.dp,
                    contentDescription = stringResource(
                        R.string.a11y_forecast_summary,
                        amountText,
                        forecast?.days ?: days,
                        chargeCountText
                    ),
                    lineColor = Stitch.emerald,
                    fillColor = Stitch.emerald,
                    labelColor = Stitch.slate,
                    valueFormatter = { MoneyUtils.format(it, currency) },
                    series = series,
                    markerBackground = Stitch.card,
                    capMinor = budgetMinor,
                    points = points,
                    selectedIndex = selected,
                    onSelect = { selected = it },
                    hintText = stringResource(R.string.insights_trend_drag_hint),
                    capLabel = capDisplay
                )
            }
        }
    }
}

@Composable
private fun TrialGuardSection(vm: AppViewModel, onOpenItem: (Long) -> Unit, withinDays: Int = 7) {
    val items by vm.items.collectAsStateWithLifecycle()
    val warnings = TrialGuard.trialsEndingSoon(items, withinDays)
    val exposure = TrialGuard.exposureByCurrency(warnings)
    var showReviewSheet by remember { mutableStateOf(false) }
    if (warnings.isEmpty()) {
        SectionTitle(title = stringResource(R.string.trial_guard_title))
        Spacer(Modifier.height(Spacing.xs))
        AppCard(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = stringResource(R.string.trial_guard_empty, withinDays),
                style = RenewalTheme.typography.bodyMedium,
                color = Stitch.slate
            )
        }
        return
    }
    val exposureText = compactCurrencyTotals(exposure)
    val pillText = if (warnings.size == 1) {
        stringResource(R.string.trial_guard_one_pill)
    } else {
        stringResource(R.string.trial_guard_active_pill, warnings.size)
    }
    val first = warnings.first()
    MetalPassCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            SolidCrimsonPill(text = pillText)
            Text(
                text = stringResource(R.string.trial_guard_next_date, formatShortDate(first.item.nextRenewalEpochDay)),
                style = RenewalTheme.typography.rowMetaBadge,
                color = Stitch.white.copy(alpha = 0.72f)
            )
        }
        Spacer(Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = if (exposureText.isNotBlank()) {
                        stringResource(R.string.trial_guard_at_risk, exposureText)
                    } else {
                        stringResource(R.string.trial_guard_total, first.item.name)
                    },
                    style = RenewalTheme.typography.titleLarge.withTnum(),
                    color = Stitch.white
                )
                Text(
                    text = stringResource(R.string.trial_guard_auto_converts),
                    style = RenewalTheme.typography.rowSubtitle,
                    color = Stitch.white.copy(alpha = 0.72f)
                )
            }
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Stitch.white)
                    .clickable { showReviewSheet = true }
                    .padding(horizontal = 16.dp, vertical = 9.dp)
            ) {
                Text(
                    text = stringResource(R.string.home_review_action),
                    style = RenewalTheme.typography.labelMedium,
                    color = Stitch.obsidianCore,
                    maxLines = 1
                )
            }
        }
    }
    if (showReviewSheet) {
        StitchSheet(onDismiss = { showReviewSheet = false }) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.trial_guard_title),
                    style = RenewalTheme.typography.modalTitle,
                    color = Stitch.ink
                )
                CircleIconButton(
                    icon = Ms.Close,
                    contentDescription = stringResource(R.string.cancel_label),
                    onClick = { showReviewSheet = false },
                    size = 32.dp,
                    iconSize = 18.dp,
                    container = Stitch.canvas,
                    bordered = false
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                warnings.forEach { warning ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = Layout.touchTarget)
                            .clip(RenewalTheme.shapes.shape)
                            .background(Stitch.canvas)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ServiceMonogram(
                            name = warning.item.name,
                            category = warning.item.category,
                            size = 38.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = warning.item.name,
                                style = RenewalTheme.typography.rowTitle,
                                color = Stitch.ink
                            )
                            Text(
                                text = stringResource(
                                    R.string.trial_guard_body,
                                    if (warning.convertsToMinor > 0L) {
                                        MoneyUtils.format(warning.convertsToMinor, warning.item.currencyCode)
                                    } else {
                                        stringResource(R.string.free_label)
                                    },
                                    daysLabel(warning.daysLeft.toInt())
                                ),
                                style = RenewalTheme.typography.rowSubtitle,
                                color = Stitch.slate
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Stitch.obsidian)
                                .clickable {
                                    showReviewSheet = false
                                    onOpenItem(warning.item.id)
                                }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.open_label),
                                style = RenewalTheme.typography.pillText,
                                color = Stitch.onObsidian
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PriceRisesSection(vm: AppViewModel, onOpenItem: (Long) -> Unit) {
    val items by vm.items.collectAsStateWithLifecycle()
    val summaries by produceState(initialValue = emptyList<PriceChange.Summary>(), items) {
        value = withContext(Dispatchers.IO) {
            items.mapNotNull { item -> runCatching { vm.loadPriceSummary(item.id) }.getOrNull() }
        }
    }
    val rises = TrialGuard.priceRises(items, summaries)
    val scheme = MaterialTheme.colorScheme
    SectionTitle(title = stringResource(R.string.price_rises_title))
    Spacer(Modifier.height(Spacing.xs))
    AppCard(modifier = Modifier.fillMaxWidth()) {
        if (rises.isEmpty()) {
            Text(
                text = stringResource(R.string.price_rises_empty),
                style = RenewalTheme.typography.bodyMedium,
                color = Stitch.slate
            )
        } else {
            val totalText = compactCurrencyTotals(TrialGuard.totalRiseByCurrency(rises))
            if (totalText.isNotBlank()) {
                Text(
                    text = stringResource(R.string.price_rises_total, totalText),
                    style = RenewalTheme.typography.titleSmall,
                    color = Stitch.crimsonInk
                )
                Spacer(Modifier.height(Spacing.sm))
            }
            rises.forEachIndexed { index, rise ->
                if (index > 0) {
                    Spacer(Modifier.height(Spacing.xs))
                    HorizontalDivider(color = Stitch.track)
                    Spacer(Modifier.height(Spacing.xs))
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = Layout.touchTarget),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = rise.name,
                            style = RenewalTheme.typography.bodyMedium,
                            color = Stitch.ink
                        )
                        Spacer(Modifier.height(Spacing.xxs))
                        val percentText = rise.percent?.let {
                            stringResource(R.string.percent_value, it.roundToInt())
                        } ?: ""
                        Text(
                            text = stringResource(
                                R.string.price_rises_row,
                                MoneyUtils.format(rise.deltaMinor, rise.currencyCode),
                                percentText
                            ),
                            style = RenewalTheme.typography.bodySmall,
                            color = Stitch.slate
                        )
                    }
                    Spacer(Modifier.width(Spacing.xs))
                    AppButton(
                        label = stringResource(R.string.open_label),
                        onClick = { onOpenItem(rise.itemId) },
                        style = AppButtonStyle.TEXT,
                        compact = true
                    )
                }
            }
        }
    }
}


@Composable
private fun UnusedSubscriptionsSection(vm: AppViewModel) {
    val items by vm.items.collectAsStateWithLifecycle()
    val idleDays by vm.settings.unusedCheckDays.collectAsStateWithLifecycle(initialValue = 30)
    val nowMs = remember { System.currentTimeMillis() }
    var snoozedThisSession by rememberSaveable { mutableStateOf(false) }
    var showUnusedDialog by remember { mutableStateOf(false) }
    val idle = remember(items, idleDays, nowMs) {
        items.filter { item ->
            item.isActive && item.costMinor > 0L &&
                nowMs - item.updatedAtEpochMs > idleDays.toLong() * 86_400_000L
        }
    }
    if (idle.isEmpty() || snoozedThisSession) return
    val activeCurrency = items.firstOrNull { it.isActive }?.currencyCode ?: MoneyUtils.defaultCurrencyCode()
    val totalMonthlyMinor = items.filter { it.isActive && it.currencyCode == activeCurrency && it.costMinor > 0L }
        .sumOf { SpendCalculator.monthlyEquivalent(it) }
    AppCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { showUnusedDialog = true },
        contentPadding = PaddingValues(20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.unused_section_title),
                        style = RenewalTheme.typography.rowTitle,
                        color = Stitch.ink
                    )
                    AmberPill(text = stringResource(R.string.unused_idle_count, idle.size))
                }
                Text(
                    text = stringResource(R.string.unused_subtitle, idleDays),
                    style = RenewalTheme.typography.bodySmall,
                    color = Stitch.slate
                )
            }
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Stitch.crimsonPill)
                    .clickable { showUnusedDialog = true }
                    .padding(horizontal = 12.dp, vertical = 7.dp)
            ) {
                Text(
                    text = stringResource(R.string.unused_check_review),
                    style = RenewalTheme.typography.pillText,
                    color = Stitch.crimsonInk,
                    maxLines = 1
                )
            }
        }
    }
    if (showUnusedDialog) {
        UnusedCheckDialog(
            idleItems = idle,
            idleDaysThreshold = idleDays,
            totalMonthlyMinor = totalMonthlyMinor,
            currencyCode = activeCurrency,
            onDismiss = { showUnusedDialog = false },
            onSnooze30d = {
                snoozedThisSession = true
                showUnusedDialog = false
            },
            onCancelSelected = { chosen ->
                chosen.forEach { vm.cancel(it, null) }
                showUnusedDialog = false
            }
        )
    }
}

@Composable
private fun CancellationSavingsSection(vm: AppViewModel) {
    val items by vm.items.collectAsStateWithLifecycle()
    val summary = remember(items) { CancellationSavings.summarize(items) }
    val scheme = MaterialTheme.colorScheme
    SectionTitle(title = stringResource(R.string.cancelled_savings_title))
    Spacer(Modifier.height(Spacing.xs))
    AppCard(modifier = Modifier.fillMaxWidth()) {
        if (summary.cancelledCount == 0) {
            Text(
                text = stringResource(R.string.cancelled_savings_empty),
                style = RenewalTheme.typography.bodyMedium,
                color = Stitch.slate
            )
        } else {
            val annualText = compactCurrencyTotals(summary.annualizedSavedByCurrency)
            if (annualText.isNotBlank()) {
                Text(
                    text = stringResource(R.string.cancelled_savings_annual, annualText),
                    style = RenewalTheme.typography.titleSmall,
                    color = Stitch.emeraldInk
                )
                Spacer(Modifier.height(Spacing.xs))
            }
            Text(
                text = pluralStringResource(R.plurals.cancelled_count, summary.cancelledCount, summary.cancelledCount),
                style = RenewalTheme.typography.bodySmall,
                color = Stitch.slate
            )
            val sinceText = compactCurrencyTotals(summary.savedSinceCancelByCurrency)
            if (sinceText.isNotBlank()) {
                Spacer(Modifier.height(Spacing.xs))
                Text(
                    text = stringResource(R.string.cancelled_savings_since, sinceText),
                    style = RenewalTheme.typography.bodySmall,
                    color = Stitch.slate
                )
            }
            if (summary.byReason.isNotEmpty()) {
                Spacer(Modifier.height(Spacing.sm))
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    summary.byReason.entries.sortedByDescending { it.value }.forEach { (key, count) ->
                        Text(
                            text = stringResource(R.string.cancel_reason_count, cancelReasonLabel(key), count),
                            style = RenewalTheme.typography.bodySmall,
                            color = Stitch.ink
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PaymentHistorySection(vm: AppViewModel) {
    val payments by vm.payments.collectAsStateWithLifecycle()
    val scheme = MaterialTheme.colorScheme
    val formatTimestamp = rememberPaymentTimestampFormatter()
    SectionTitle(title = stringResource(R.string.payment_history_title))
    Spacer(Modifier.height(Spacing.xs))
    AppCard(modifier = Modifier.fillMaxWidth()) {
        if (payments.isEmpty()) {
            Text(
                text = stringResource(R.string.payment_history_empty),
                style = RenewalTheme.typography.bodySmall,
                color = Stitch.slate
            )
        } else {
            Text(
                text = pluralStringResource(R.plurals.payment_history_count, payments.size, payments.size),
                style = RenewalTheme.typography.bodySmall,
                color = Stitch.slate
            )
            Spacer(Modifier.height(Spacing.xs))
            val shownPayments = payments.take(8)
            shownPayments.forEachIndexed { index, record ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = Layout.touchTarget)
                        .padding(vertical = Spacing.xs),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = record.itemName,
                            style = RenewalTheme.typography.titleSmall,
                            color = Stitch.ink
                        )
                        Spacer(Modifier.height(Spacing.xxs))
                        Text(
                            text = formatTimestamp(record.paidAtEpochMs),
                            style = RenewalTheme.typography.bodySmall,
                            color = Stitch.slate
                        )
                    }
                    Spacer(Modifier.width(Spacing.sm))
                    Text(
                        text = MoneyUtils.format(record.amountMinor, record.currencyCode),
                        style = RenewalTheme.typography.money,
                        color = Stitch.ink,
                        textAlign = TextAlign.End
                    )
                }
                if (index != shownPayments.lastIndex) {
                    HorizontalDivider(color = Stitch.track)
                }
            }
            if (payments.size > 8) {
                val older = payments.size - 8
                Spacer(Modifier.height(Spacing.xs))
                Text(
                    text = pluralStringResource(R.plurals.payment_history_more, older, older),
                    style = RenewalTheme.typography.bodySmall,
                    color = Stitch.slate
                )
            }
        }
    }
}

@Composable
private fun StatsSection(
    vm: AppViewModel,
    onOpenItem: (Long) -> Unit,
    onOpenSettings: (() -> Unit)?
) {
    val items by vm.items.collectAsStateWithLifecycle()
    val totals by vm.totals.collectAsStateWithLifecycle()
    val budgetMinor by vm.settings.monthlyBudgetMinor.collectAsStateWithLifecycle(initialValue = 0L)
    val scheme = MaterialTheme.colorScheme
    val colors = RenewalTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val recapSubject = stringResource(R.string.recap_subject)
    val recapChooserTitle = stringResource(R.string.recap_chooser_title)
    val createExcelDoc = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(ExcelExport.MIME_TYPE)
    ) { uri: Uri? ->
        if (uri != null) scope.launch {
            runCatching {
                val bytes = vm.exportExcel()
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { out -> out.write(bytes) }
                        ?: error("Cannot open output stream")
                }
            }.onSuccess {
                vm.postMessage(UiMessage.ExcelExported)
            }.onFailure {
                vm.postMessage(UiMessage.ExportFailed)
            }
        }
    }
    if (items.isEmpty()) return
    val byCategory = remember(items) { SpendCalculator.byCategory(items).filterValues { it > 0 } }
    SectionTitle(title = stringResource(R.string.stats_by_category))
    Spacer(Modifier.height(Spacing.xs))
    AppCard(modifier = Modifier.fillMaxWidth()) {
        if (byCategory.isEmpty()) {
            Text(
                text = stringResource(R.string.stats_no_paid),
                style = RenewalTheme.typography.bodySmall,
                color = Stitch.slate
            )
        } else {
            val max = byCategory.values.maxOrNull() ?: 1L
            val currency = totals.firstOrNull()?.currencyCode ?: MoneyUtils.defaultCurrencyCode()
            byCategory.entries.sortedByDescending { it.value }.forEach { entry ->
                CategorySpendRow(
                    label = categoryLabel(entry.key),
                    amountText = stringResource(R.string.stats_per_month, MoneyUtils.format(entry.value, currency)),
                    fraction = entry.value.toFloat() / max.toFloat(),
                    color = colors.categoryColor(entry.key.name).toColor()
                )
            }
        }
        val first = totals.firstOrNull()
        if (first != null) {
            Spacer(Modifier.height(Spacing.xs))
            Text(
                text = stringResource(R.string.stats_next30, MoneyUtils.format(first.next30DaysMinor, first.currencyCode)),
                style = RenewalTheme.typography.bodyMedium,
                color = Stitch.ink
            )
        }
    }
    Spacer(Modifier.height(Spacing.xl))
    AnnualSection(vm = vm, items = items)
    Spacer(Modifier.height(Spacing.xl))
    BudgetSection(
        vm = vm,
        items = items,
        budgetMinor = budgetMinor,
        onOpenItem = onOpenItem,
        onOpenSettings = onOpenSettings
    )
    Spacer(Modifier.height(Spacing.md))
    AppButton(
        label = stringResource(R.string.recap_action),
        onClick = {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, recapSubject)
                putExtra(Intent.EXTRA_TEXT, ShareReport.buildYearRecap(items, LocalDate.now()))
            }
            context.startActivity(Intent.createChooser(intent, recapChooserTitle))
        },
        style = AppButtonStyle.OUTLINE,
        icon = Ms.IosShare,
        modifier = Modifier.fillMaxWidth()
    )
    Spacer(Modifier.height(Spacing.xs))
    AppButton(
        label = stringResource(R.string.excel_export_action),
        onClick = { createExcelDoc.launch("renewals-report-${LocalDate.now().year}.xlsx") },
        style = AppButtonStyle.OUTLINE,
        icon = AppIcons.FileSpreadsheet,
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun AnnualSection(vm: AppViewModel, items: List<RenewalItem>) {
    val scheme = MaterialTheme.colorScheme
    val colors = RenewalTheme.colors
    val currency = remember(items) { AnnualReport.primaryCurrency(items) } ?: return
    val report = remember(items, currency) { AnnualReport.build(items, currency) }
    if (report.slices.isEmpty() || report.yearlyTotalMinor == 0L) return
    SectionTitle(title = stringResource(R.string.stats_yearly_by_category))
    Spacer(Modifier.height(Spacing.xs))
    AppCard(modifier = Modifier.fillMaxWidth()) {
        val yearlyText = MoneyUtils.format(report.yearlyTotalMinor, currency)
        CategoryDonutChart(
            slices = report.slices.mapIndexed { index, slice ->
                DonutSlice(
                    label = categoryLabel(slice.category),
                    value = slice.yearlyMinor,
                    color = colors.chartAt(index).toColor()
                )
            },
            modifier = Modifier
                .size(156.dp)
                .align(Alignment.CenterHorizontally),
            strokeWidth = 18.dp,
            contentDescription = stringResource(R.string.a11y_chart_summary, yearlyText)
        ) {
            Text(
                text = yearlyText,
                style = RenewalTheme.typography.money,
                color = Stitch.ink,
                maxLines = 1,
                autoSize = AutoSizePresets.rowTrailing
            )
        }
        Spacer(Modifier.height(Spacing.md))
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            report.slices.forEachIndexed { index, slice ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(Spacing.xs)
                            .clip(CircleShape)
                            .background(colors.chartAt(index).toColor())
                    )
                    Spacer(Modifier.width(Spacing.sm))
                    Text(
                        text = categoryLabel(slice.category),
                        style = RenewalTheme.typography.bodyMedium,
                        color = Stitch.ink,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(Spacing.sm))
                    Text(
                        text = MoneyUtils.format(slice.yearlyMinor, currency),
                        style = RenewalTheme.typography.money,
                        color = Stitch.ink
                    )
                }
            }
        }
        Spacer(Modifier.height(Spacing.sm))
        Text(
            text = report.topItemName?.let {
                stringResource(R.string.stats_per_year_biggest, yearlyText, it)
            } ?: stringResource(R.string.stats_per_year, yearlyText),
            style = RenewalTheme.typography.bodySmall,
            color = Stitch.slate
        )
    }
}

@Composable
private fun BudgetSection(
    vm: AppViewModel,
    items: List<RenewalItem>,
    budgetMinor: Long,
    onOpenItem: (Long) -> Unit,
    onOpenSettings: (() -> Unit)?
) {
    val scheme = MaterialTheme.colorScheme
    val colors = RenewalTheme.colors
    val today = remember { LocalDate.now() }
    val budget = remember(items, budgetMinor, today) { BudgetGuardrail.stateFor(items, budgetMinor, today) }
    val forecast = remember(items, today) { BudgetGuardrail.forecast(items, days = 90, today = today) }
    val events = remember(items, today) { BudgetGuardrail.events(items, days = 90, today = today) }
    if (budget == null && forecast == null) return
    SectionTitle(title = stringResource(R.string.budget_section))
    Spacer(Modifier.height(Spacing.xs))
    AppCard(modifier = Modifier.fillMaxWidth()) {
        if (budget != null && budget.status == BudgetStatus.NO_BUDGET) {
            Text(
                text = stringResource(R.string.budget_no_budget_hint),
                style = RenewalTheme.typography.bodyMedium,
                color = Stitch.slate
            )
            if (onOpenSettings != null) {
                Spacer(Modifier.height(Spacing.sm))
                AppButton(
                    label = stringResource(R.string.budget_set_action),
                    onClick = onOpenSettings,
                    style = AppButtonStyle.OUTLINE,
                    icon = AppIcons.Target,
                    compact = true
                )
            }
        } else if (budget != null) {
            val statusText = when (budget.status) {
                BudgetStatus.NEAR_LIMIT -> stringResource(
                    R.string.budget_status_near,
                    MoneyUtils.format(budget.monthlyMinor, budget.currencyCode),
                    MoneyUtils.format(budget.budgetMinor, budget.currencyCode),
                    budget.percentUsed
                )
                BudgetStatus.OVER -> stringResource(
                    R.string.budget_status_over,
                    MoneyUtils.format(budget.monthlyMinor, budget.currencyCode),
                    MoneyUtils.format(budget.budgetMinor, budget.currencyCode),
                    budget.percentUsed,
                    MoneyUtils.format(budget.overByMinor, budget.currencyCode)
                )
                else -> stringResource(
                    R.string.budget_status_under,
                    MoneyUtils.format(budget.monthlyMinor, budget.currencyCode),
                    MoneyUtils.format(budget.budgetMinor, budget.currencyCode),
                    budget.percentUsed
                )
            }
            val statusColor = when (budget.status) {
                BudgetStatus.OVER -> scheme.error
                BudgetStatus.NEAR_LIMIT -> colors.warning.toColor()
                else -> scheme.onSurface
            }
            Text(text = statusText, style = RenewalTheme.typography.titleSmall, color = statusColor)
            Spacer(Modifier.height(Spacing.sm))
            val description = stringResource(R.string.a11y_budget_progress, budget.percentUsed)
            BudgetGauge(
                progress = budget.percentUsed / 100f,
                modifier = Modifier
                    .size(132.dp)
                    .align(Alignment.CenterHorizontally),
                progressColor = if (budget.status == BudgetStatus.OVER) {
                    Stitch.crimson
                } else {
                    Stitch.emerald
                },
                progressColorEnd = Stitch.cobalt,
                contentDescription = description
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stringResource(R.string.percent_value, budget.percentUsed),
                        style = RenewalTheme.typography.titleLarge,
                        color = Stitch.ink
                    )
                    Text(
                        text = stringResource(R.string.budget_amount_label),
                        style = RenewalTheme.typography.labelSmall,
                        color = Stitch.slate
                    )
                }
            }
            Spacer(Modifier.height(Spacing.sm))
            Text(
                text = if (budget.status == BudgetStatus.OVER) {
                    stringResource(
                        R.string.budget_status_over_plain,
                        MoneyUtils.format(budget.overByMinor, budget.currencyCode)
                    )
                } else {
                    stringResource(
                        R.string.budget_remaining,
                        MoneyUtils.format(budget.remainingMinor, budget.currencyCode)
                    )
                },
                style = RenewalTheme.typography.bodySmall,
                color = if (budget.status == BudgetStatus.OVER) scheme.error else scheme.onSurfaceVariant
            )
        }
        if (forecast != null) {
            Spacer(Modifier.height(Spacing.md))
            if (forecast.eventCount == 0) {
                Text(
                    text = stringResource(R.string.forecast_title),
                    style = RenewalTheme.typography.titleSmall,
                    color = Stitch.ink
                )
                Spacer(Modifier.height(Spacing.xs))
                Text(
                    text = stringResource(R.string.forecast_empty),
                    style = RenewalTheme.typography.bodyMedium,
                    color = Stitch.slate
                )
            } else {
                ForecastMonthsBlock(
                    forecast = forecast,
                    events = events,
                    today = today,
                    budgetMinor = budgetMinor,
                    onOpenItem = onOpenItem
                )
            }
        }
    }
}

/**
 * Interactive replacement for the old "Next 90 days" text block: a month-by-month bar chart
 * where each bar is tappable and drives the charge list underneath (tappable rows open the
 * item). Solves the clipping/plain-text problems while making the forecast explorable.
 */
@Composable
private fun CategoryBreakdownSection(items: List<RenewalItem>, days: Int) {
    val colors = RenewalTheme.colors
    val forecast = remember(items, days) { BudgetGuardrail.forecast(items, days = days) } ?: return
    val active = remember(items) { items.filter { it.isActive && it.costMinor > 0L } }
    val currency = remember(active, forecast) {
        forecast.currencyCode.takeIf { it.isNotBlank() }
            ?: active.firstOrNull()?.currencyCode
            ?: MoneyUtils.defaultCurrencyCode()
    }
    val sameCurrencyActive = remember(active, currency) { active.filter { it.currencyCode == currency } }
    val byCategory = remember(sameCurrencyActive) { SpendCalculator.byCategory(sameCurrencyActive).filterValues { it > 0 } }
    if (byCategory.isEmpty()) return
    val total = byCategory.values.sum().coerceAtLeast(1L)
    val sorted = byCategory.entries.sortedByDescending { it.value }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.insights_by_category),
                style = RenewalTheme.typography.sectionHeading,
                color = Stitch.ink
            )
            Text(
                text = stringResource(R.string.insights_category_count_total, sorted.size, MoneyUtils.format(total, currency)),
                style = RenewalTheme.typography.bodySmall,
                color = Stitch.slate
            )
        }

        AppCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Box(
                    modifier = Modifier.size(112.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CategoryDonutChart(
                        slices = sorted.map { entry ->
                            DonutSlice(
                                label = categoryLabel(entry.key),
                                value = entry.value,
                                color = categoryBadgeColors(entry.key).second
                            )
                        },
                        modifier = Modifier.size(112.dp),
                        strokeWidth = 14.dp,
                        contentDescription = stringResource(R.string.a11y_chart_summary, MoneyUtils.format(total, currency))
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = MoneyUtils.format(total, currency),
                                style = RenewalTheme.typography.rowAmount,
                                color = Stitch.ink,
                                maxLines = 1,
                                softWrap = false,
                                autoSize = AutoSizePresets.rowTitle
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = stringResource(R.string.stats_per_month_short),
                                style = RenewalTheme.typography.labelSmall,
                                color = Stitch.slate
                            )
                        }
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    sorted.take(3).forEach { entry ->
                        val pct = ((entry.value * 100f) / total).roundToInt()
                        val dotColor = categoryBadgeColors(entry.key).second
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(dotColor))
                                Spacer(Modifier.width(8.dp))
                                val catLabel = categoryLabel(entry.key)
                                val singleWordCat = ' ' !in catLabel.trim()
                                Text(
                                    text = catLabel,
                                    style = RenewalTheme.typography.rowSubtitle.copy(fontWeight = FontWeight.Medium),
                                    color = Stitch.ink,
                                    maxLines = if (singleWordCat) 1 else 2,
                                    softWrap = !singleWordCat,
                                    autoSize = if (singleWordCat) {
                                        AutoSizePresets.rowTrailing
                                    } else {
                                        null
                                    }
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "$pct%",
                                style = RenewalTheme.typography.labelMedium.withTnum(),
                                color = Stitch.ink
                            )
                        }
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            sorted.forEachIndexed { index, entry ->
                val pct = ((entry.value * 100f) / total).roundToInt()
                val (tint, fill) = categoryBadgeColors(entry.key)
                val shape = when (index) {
                    0 -> RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 5.dp, bottomEnd = 5.dp)
                    sorted.lastIndex -> RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp, bottomStart = 20.dp, bottomEnd = 20.dp)
                    else -> RoundedCornerShape(5.dp)
                }
                val names = sameCurrencyActive.filter { it.category == entry.key }.joinToString(", ") { it.name }
                AppCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = shape,
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                IconTile(
                                    icon = categoryIcon(entry.key),
                                    container = tint,
                                    content = fill,
                                    size = 40.dp
                                )
                                Spacer(Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = categoryLabel(entry.key),
                                        style = RenewalTheme.typography.rowTitle,
                                        color = Stitch.ink,
                                        maxLines = 2
                                    )
                                    Spacer(Modifier.height(3.dp))
                                    Text(
                                        text = names,
                                        style = RenewalTheme.typography.rowSubtitle,
                                        color = Stitch.slate,
                                        maxLines = 2
                                    )
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = MoneyUtils.format(entry.value, currency),
                                    style = RenewalTheme.typography.rowAmount,
                                    color = Stitch.ink
                                )
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    text = "$pct%",
                                    style = RenewalTheme.typography.rowMetaBadge,
                                    color = Stitch.slate
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(Stitch.track)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth((pct / 100f).coerceIn(0f, 1f))
                                    .height(4.dp)
                                    .clip(CircleShape)
                                    .background(fill)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun categoryBadgeColors(category: RenewalCategory): Pair<Color, Color> = when (category) {
    RenewalCategory.PRODUCTIVITY, RenewalCategory.PRODUCTIVITY_AI -> Stitch.emeraldPill to Stitch.emerald
    RenewalCategory.AI_ASSISTANT -> Stitch.colors.violetPill.toColor() to Stitch.colors.violet.toColor()
    RenewalCategory.ENTERTAINMENT, RenewalCategory.OTHER, RenewalCategory.SUBSCRIPTION, RenewalCategory.TRIAL ->
        Stitch.cobaltPill to Stitch.cobalt
    RenewalCategory.CLOUD_STORAGE, RenewalCategory.UTILITIES -> Stitch.amberPill to Stitch.amber
    RenewalCategory.SECURITY, RenewalCategory.PHOTOGRAPHY, RenewalCategory.HEALTH, RenewalCategory.WARRANTY, RenewalCategory.INSURANCE ->
        Stitch.crimsonPill to Stitch.crimson
}

@Composable
private fun MonthlyExpenseSection(vm: AppViewModel, items: List<RenewalItem>, days: Int) {
    val budgetMinor by vm.settings.monthlyBudgetMinor.collectAsStateWithLifecycle(initialValue = 0L)
    val payments by vm.payments.collectAsStateWithLifecycle()
    val today = remember { LocalDate.now() }
    val forecast = remember(items, days, today) { BudgetGuardrail.forecast(items, days = days, today = today) }
    val currency = forecast?.currencyCode
        ?: payments.firstOrNull()?.currencyCode?.takeIf { it.isNotBlank() }
        ?: MoneyUtils.defaultCurrencyCode()
    val months = remember(today) {
        val end = YearMonth.from(today)
        (5 downTo 0).map { end.minusMonths(it.toLong()) }
    }
    val monthTotals = remember(months, currency, payments, items, today) {
        months.map { month -> monthSpendMinor(month, currency, payments, items, today) }
    }
    val monthShort = rememberDateFormatter("MMM")
    var selectedBar by remember(months) { mutableIntStateOf(months.lastIndex.coerceAtLeast(0)) }
    val bars = remember(months, monthTotals, selectedBar) {
        months.mapIndexed { index, month ->
            BarDatum(
                label = month.atDay(1).format(monthShort),
                amountMinor = monthTotals[index],
                highlight = index == selectedBar
            )
        }
    }
    val clampedIndex = selectedBar.coerceIn(0, (monthTotals.size - 1).coerceAtLeast(0))
    val selectedValue = monthTotals.getOrNull(clampedIndex) ?: 0L
    val selectedLabel = months.getOrNull(clampedIndex)?.atDay(1)?.format(monthShort) ?: ""
    val readout = stringResource(R.string.insights_month_readout, selectedLabel, MoneyUtils.format(selectedValue, currency))
    val capText = if (budgetMinor > 0L) {
        stringResource(R.string.insights_cap_value, MoneyUtils.format(budgetMinor, currency))
    } else {
        ""
    }

    AppCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(20.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.insights_monthly_expense),
                        style = RenewalTheme.typography.rowTitle,
                        color = Stitch.ink
                    )
                    Text(
                        text = stringResource(R.string.insights_monthly_expense_subtitle),
                        style = RenewalTheme.typography.rowSubtitle,
                        color = Stitch.slate
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = readout,
                    style = RenewalTheme.typography.rowAmount,
                    color = Stitch.ink,
                    maxLines = 1,
                    autoSize = AutoSizePresets.rowTitle
                )
            }
            MonthlyBarsChart(
                bars = bars,
                modifier = Modifier.fillMaxWidth(),
                height = 118.dp,
                contentDescription = stringResource(R.string.a11y_monthly_bars_summary, MoneyUtils.format(selectedValue, currency), 180),
                valueFormatter = { MoneyUtils.format(it, currency) },
                onBarSelected = { idx -> if (idx >= 0) selectedBar = idx },
                capMinor = budgetMinor,
                capLabel = capText
            )
        }
    }
}

@Composable
private fun UpcomingByCategorySection(items: List<RenewalItem>) {
    val active = remember(items) { items.filter { it.isActive && it.costMinor > 0L } }
    val currency = remember(active) {
        AnnualReport.primaryCurrency(active)
            ?: active.firstOrNull()?.currencyCode
            ?: MoneyUtils.defaultCurrencyCode()
    }
    val sameCurrencyActive = remember(active, currency) { active.filter { it.currencyCode == currency } }
    val byCategory = remember(sameCurrencyActive) { SpendCalculator.byCategory(sameCurrencyActive).filterValues { it > 0 } }
    if (byCategory.isEmpty()) return
    val sorted = byCategory.entries.sortedByDescending { it.value }
    val monthlyTotal = sorted.sumOf { it.value }
    val yearlyTotal = monthlyTotal * 12

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.insights_upcoming_by_category),
                style = RenewalTheme.typography.sectionHeading,
                color = Stitch.ink
            )
            Text(
                text = stringResource(R.string.insights_monthly_annual),
                style = RenewalTheme.typography.rowSubtitle,
                color = Stitch.slate
            )
        }
        AppCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(0.dp)) {
            Column {
                sorted.forEachIndexed { index, entry ->
                    val names = sameCurrencyActive.filter { it.category == entry.key }.joinToString(", ") { "${it.name} ${MoneyUtils.format(SpendCalculator.monthlyEquivalent(it), currency)}" }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            val dotColor = categoryBadgeColors(entry.key).second
                            Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(dotColor))
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = categoryLabel(entry.key),
                                    style = RenewalTheme.typography.rowTitle,
                                    color = Stitch.ink
                                )
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    text = names,
                                    style = RenewalTheme.typography.rowSubtitle,
                                    color = Stitch.slate,
                                    maxLines = 2
                                )
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = MoneyUtils.format(entry.value, currency) + stringResource(R.string.stats_per_month_short),
                                style = RenewalTheme.typography.rowAmount,
                                color = Stitch.ink
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = MoneyUtils.format(entry.value * 12, currency) + stringResource(R.string.unused_per_year),
                                style = RenewalTheme.typography.rowMetaBadge.copy(fontWeight = FontWeight.Normal),
                                color = Stitch.slate
                            )
                        }
                    }
                    if (index != sorted.lastIndex) {
                        HorizontalDivider(color = Stitch.track)
                    }
                }
                HorizontalDivider(color = Stitch.track)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Stitch.canvas.copy(alpha = 0.6f))
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.insights_total_expected),
                            style = RenewalTheme.typography.sectionHeading,
                            color = Stitch.ink
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = stringResource(R.string.insights_active_subscriptions, sameCurrencyActive.size),
                            style = RenewalTheme.typography.rowSubtitle,
                            color = Stitch.slate
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = MoneyUtils.format(monthlyTotal, currency) + stringResource(R.string.stats_per_month_short),
                            style = RenewalTheme.typography.rowAmount,
                            color = Stitch.emeraldInk
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = MoneyUtils.format(yearlyTotal, currency) + stringResource(R.string.unused_per_year),
                            style = RenewalTheme.typography.rowMetaBadge.copy(fontWeight = FontWeight.Normal),
                            color = Stitch.slate
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ForecastMonthsBlock(
    forecast: BudgetGuardrail.Forecast,
    events: List<BudgetGuardrail.ChargeEvent>,
    today: LocalDate,
    budgetMinor: Long,
    onOpenItem: (Long) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val months = remember(today, forecast.days) {
        val start = YearMonth.from(today)
        val end = YearMonth.from(today.plusDays(forecast.days.toLong()))
        buildList {
            var cursor = start
            while (!cursor.isAfter(end)) {
                add(cursor)
                cursor = cursor.plusMonths(1)
            }
        }
    }
    var selectedIndex by remember(months) { mutableIntStateOf(0) }
    val safeIndex = selectedIndex.coerceIn(0, (months.size - 1).coerceAtLeast(0))
    val monthTotals = remember(events, months) {
        months.map { month -> events.filter { YearMonth.from(it.date) == month }.sumOf { it.amountMinor } }
    }
    val monthShort = rememberDateFormatter("MMM")
    val monthLong = rememberDateFormatter("MMMM yyyy")
    val dayNumber = rememberDateFormatter("d")
    val bars = remember(months, monthTotals, safeIndex) {
        months.mapIndexed { index, month ->
            BarDatum(
                label = month.atDay(1).format(monthShort),
                amountMinor = monthTotals[index],
                highlight = index == safeIndex
            )
        }
    }
    val selectedMonth = months.getOrNull(safeIndex)
    val selectedEvents = remember(events, selectedMonth) {
        if (selectedMonth == null) emptyList() else events.filter { YearMonth.from(it.date) == selectedMonth }
    }
    Column {
        // One type scale for the whole block: moneyLarge (total), titleSmall for every primary
        // line (month header + amount, item name, day number, row amount), bodySmall muted for
        // secondary lines (charge count, tap hint, month abbreviation, category), and labelSmall
        // for chart axis labels. The day and name columns share the same two-line structure so
        // their baselines line up.
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.forecast_title),
                style = RenewalTheme.typography.titleSmall,
                color = Stitch.ink,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(Spacing.sm))
            Text(
                text = chargesLabel(forecast.eventCount),
                style = RenewalTheme.typography.bodySmall,
                color = Stitch.slate
            )
        }
        Spacer(Modifier.height(Spacing.xxs))
        val forecastTotalText = MoneyUtils.format(forecast.totalMinor, forecast.currencyCode)
        Text(
            text = forecastTotalText,
            style = RenewalTheme.typography.moneyLarge,
            color = Stitch.ink
        )
        Spacer(Modifier.height(Spacing.sm))
        MonthlyBarsChart(
            bars = bars,
            modifier = Modifier.fillMaxWidth(),
            height = 108.dp,
            contentDescription = stringResource(
                R.string.a11y_monthly_bars_summary,
                forecastTotalText,
                forecast.days
            ),
            valueFormatter = { MoneyUtils.format(it, forecast.currencyCode) },
            onBarSelected = { index -> selectedIndex = if (index >= 0) index else 0 },
            capMinor = budgetMinor,
            capLabel = if (budgetMinor > 0L) {
                stringResource(R.string.insights_budget_cap_label, MoneyUtils.format(budgetMinor, forecast.currencyCode))
            } else {
                ""
            }
        )
        if (months.size > 1) {
            Spacer(Modifier.height(Spacing.xs))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Ms.Info,
                    contentDescription = null,
                    tint = Stitch.slate,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(Spacing.xs))
                Text(
                    text = stringResource(R.string.forecast_tap_hint),
                    style = RenewalTheme.typography.bodySmall,
                    color = Stitch.slate
                )
            }
        }
        if (selectedMonth != null) {
            Spacer(Modifier.height(Spacing.md))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = selectedMonth.atDay(1).format(monthLong),
                    style = RenewalTheme.typography.titleSmall,
                    color = Stitch.ink,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(Spacing.xs))
                Text(
                    text = MoneyUtils.format(selectedEvents.sumOf { it.amountMinor }, forecast.currencyCode),
                    style = RenewalTheme.typography.money,
                    color = Stitch.ink
                )
            }
            Spacer(Modifier.height(Spacing.xs))
            if (selectedEvents.isEmpty()) {
                Text(
                    text = stringResource(R.string.forecast_month_empty),
                    style = RenewalTheme.typography.bodySmall,
                    color = Stitch.slate
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.xxs)) {
                    selectedEvents.forEach { event ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = Layout.touchTarget)
                                .clip(RenewalTheme.shapes.shape)
                                .clickable { onOpenItem(event.item.id) }
                                .padding(horizontal = Spacing.xs, vertical = Spacing.sm),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.widthIn(min = Layout.touchTarget),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = event.date.format(dayNumber),
                                    style = RenewalTheme.typography.titleSmall,
                                    color = Stitch.ink,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(Modifier.height(Spacing.xxs))
                                Text(
                                    text = event.date.format(monthShort),
                                    style = RenewalTheme.typography.bodySmall,
                                    color = Stitch.slate,
                                    textAlign = TextAlign.Center
                                )
                            }
                            Spacer(Modifier.width(Spacing.sm))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = event.item.name,
                                    style = RenewalTheme.typography.titleSmall,
                                    color = Stitch.ink
                                )
                                Spacer(Modifier.height(Spacing.xxs))
                                Text(
                                    text = categoryLabel(event.item.category),
                                    style = RenewalTheme.typography.bodySmall,
                                    color = Stitch.slate
                                )
                            }
                            Spacer(Modifier.width(Spacing.xs))
                            Text(
                                text = MoneyUtils.format(event.amountMinor, event.currencyCode),
                                style = RenewalTheme.typography.money,
                                color = Stitch.ink
                            )
                            Icon(
                                imageVector = Ms.ChevronRight,
                                contentDescription = null,
                                tint = Stitch.slate,
                                modifier = Modifier
                                    .padding(start = Spacing.xxs)
                                    .size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
