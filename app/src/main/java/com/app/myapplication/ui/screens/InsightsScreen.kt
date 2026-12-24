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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.app.myapplication.R
import com.app.myapplication.data.RenewalItem
import com.app.myapplication.domain.AnnualReport
import com.app.myapplication.domain.BudgetGuardrail
import com.app.myapplication.domain.BudgetStatus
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
import com.app.myapplication.ui.components.AppButton
import com.app.myapplication.ui.components.AppButtonStyle
import com.app.myapplication.ui.components.AppCard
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
import com.app.myapplication.ui.components.buildForecastBuckets
import com.app.myapplication.ui.components.categoryLabel
import com.app.myapplication.ui.components.chargesLabel
import com.app.myapplication.ui.components.compactCurrencyTotals
import com.app.myapplication.ui.components.daysLabel
import com.app.myapplication.ui.components.rememberDateFormatter
import com.app.myapplication.ui.theme.Layout
import com.app.myapplication.ui.theme.RenewalTheme
import com.app.myapplication.ui.theme.Spacing
import com.app.myapplication.ui.theme.ensureContrast
import com.app.myapplication.ui.theme.toColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.YearMonth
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
    val windowLabelRes = forecastWindows.firstOrNull { it.first == days }?.second ?: R.string.forecast_title

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(
                start = Layout.edge,
                end = Layout.edge,
                top = if (onBack != null) Spacing.xs else Spacing.md,
                bottom = Spacing.lg
            )
    ) {
        if (onBack != null) {
            AppTopBar(
                modifier = Modifier.fillMaxWidth(),
                title = stringResource(R.string.insights_title),
                onBack = onBack,
                backContentDescription = stringResource(R.string.back_label)
            )
        } else {
            Text(
                text = stringResource(R.string.insights_title),
                style = RenewalTheme.typography.displaySmall,
                color = scheme.onBackground
            )
        }
        Spacer(Modifier.height(Spacing.xxs))
        Text(
            text = stringResource(windowLabelRes),
            style = RenewalTheme.typography.bodySmall,
            color = scheme.onSurfaceVariant
        )
        Spacer(Modifier.height(Spacing.md))
        val windowOptions = forecastWindows.map { stringResource(it.second) }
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
        ForecastSection(items = items, days = days)
        Spacer(Modifier.height(Spacing.xl))
        TrialGuardSection(vm = vm, onOpenItem = onOpenItem)
        Spacer(Modifier.height(Spacing.xl))
        PriceRisesSection(vm = vm, onOpenItem = onOpenItem)
        Spacer(Modifier.height(Spacing.xl))
        CancellationSavingsSection(vm = vm)
        Spacer(Modifier.height(Spacing.xl))
        PaymentHistorySection(vm = vm)
        Spacer(Modifier.height(Spacing.xl))
        StatsSection(vm = vm, onOpenItem = onOpenItem, onOpenSettings = onOpenSettings)
        Spacer(Modifier.height(Spacing.xl))
    }
}

@Composable
private fun ForecastSection(items: List<RenewalItem>, days: Int) {
    val scheme = MaterialTheme.colorScheme
    val colors = RenewalTheme.colors
    val forecast = BudgetGuardrail.forecast(items, days = days)
    if (forecast == null || forecast.eventCount == 0) {
        AppCard(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = stringResource(R.string.forecast_empty_window),
                style = RenewalTheme.typography.bodyMedium,
                color = scheme.onSurfaceVariant
            )
        }
        return
    }
    val today = remember { LocalDate.now() }
    val buckets = remember(items, days, forecast.currencyCode, today) {
        buildForecastBuckets(items, forecast.currencyCode, days, today)
    }
    val seriesSource = remember(items, days, forecast.currencyCode, today) {
        RenewalCategory.entries.mapNotNull { category ->
            val categoryBuckets = buildForecastBuckets(
                items.filter { it.category == category },
                forecast.currencyCode,
                days,
                today
            )
            if (categoryBuckets.all { it.amountMinor <= 0L }) null
            else category to categoryBuckets.map { it.amountMinor }
        }
    }
    val series = seriesSource.map { (category, values) ->
        ForecastSeries(
            label = categoryLabel(category),
            color = ensureContrast(
                colors.categoryColor(category.name),
                colors.heroStart,
                3f
            ).toColor(),
            values = values
        )
    }
    val hero = colors
    val heroShape = RenewalTheme.shapes.shape
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(heroShape)
            .background(
                Brush.linearGradient(
                    listOf(hero.heroStart.toColor(), hero.heroEnd.toColor())
                )
            )
    ) {
        HeroRingDecoration(Modifier.matchParentSize())
        Column(modifier = Modifier.padding(Spacing.lg)) {
            // The localized template ("<amount> due") is kept intact for grammar, but only the
            // amount renders at hero size - the surrounding words use the small type role so
            // the number reads as one figure instead of a giant sentence.
            val amountText = MoneyUtils.format(forecast.totalMinor, forecast.currencyCode)
            val dueTemplate = stringResource(R.string.forecast_due, amountText)
            val smallStyle = SpanStyle(
                fontSize = RenewalTheme.typography.bodySmall.fontSize,
                fontWeight = RenewalTheme.typography.bodySmall.fontWeight,
                letterSpacing = RenewalTheme.typography.bodySmall.letterSpacing,
                color = hero.onHeroMuted.toColor()
            )
            Text(
                text = buildAnnotatedString {
                    val start = dueTemplate.indexOf(amountText)
                    if (start < 0) {
                        withStyle(smallStyle) { append(dueTemplate) }
                    } else {
                        withStyle(smallStyle) { append(dueTemplate.substring(0, start)) }
                        append(amountText)
                        withStyle(smallStyle) {
                            append(dueTemplate.substring(start + amountText.length))
                        }
                    }
                },
                style = RenewalTheme.typography.moneyHero,
                color = hero.onHero.toColor(),
                maxLines = 3,
                autoSize = TextAutoSize.StepBased(
                    minFontSize = 18.sp,
                    maxFontSize = 38.sp,
                    stepSize = 0.5.sp
                )
            )
            Spacer(Modifier.height(Spacing.xs))
            val chargeCountText = chargesLabel(forecast.eventCount)
            Text(
                text = chargeCountText,
                style = RenewalTheme.typography.bodyMedium,
                color = hero.onHeroMuted.toColor()
            )
            if (buckets.isNotEmpty()) {
                Spacer(Modifier.height(Spacing.md))
                ForecastChart(
                    buckets = buckets,
                    modifier = Modifier.fillMaxWidth(),
                    contentDescription = stringResource(
                        R.string.a11y_forecast_summary,
                        amountText,
                        forecast.days,
                        chargeCountText
                    ),
                    lineColor = hero.onHero.toColor(),
                    fillColor = hero.auroraA.toColor(),
                    labelColor = hero.onHeroMuted.toColor(),
                    valueFormatter = { MoneyUtils.format(it, forecast.currencyCode) },
                    series = series,
                    markerBackground = hero.heroStart.toColor()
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
    val scheme = MaterialTheme.colorScheme
    SectionTitle(title = stringResource(R.string.trial_guard_title))
    Spacer(Modifier.height(Spacing.xs))
    if (warnings.isEmpty()) {
        AppCard(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = stringResource(R.string.trial_guard_empty, withinDays),
                style = RenewalTheme.typography.bodyMedium,
                color = scheme.onSurfaceVariant
            )
        }
        return
    }
    AppCard(modifier = Modifier.fillMaxWidth()) {
        val exposureText = compactCurrencyTotals(exposure)
        if (exposureText.isNotBlank()) {
            Text(
                text = stringResource(R.string.trial_guard_total, exposureText),
                style = RenewalTheme.typography.titleSmall,
                color = scheme.onSurface
            )
            Spacer(Modifier.height(Spacing.sm))
        }
        warnings.forEachIndexed { index, warning ->
            if (index > 0) {
                Spacer(Modifier.height(Spacing.sm))
                HorizontalDivider(color = scheme.outlineVariant)
                Spacer(Modifier.height(Spacing.sm))
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = Layout.touchTarget),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconTile(
                    icon = AppIcons.Alarm,
                    container = scheme.errorContainer,
                    content = scheme.onErrorContainer,
                    size = 36.dp
                )
                Spacer(Modifier.width(Spacing.sm))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = warning.item.name,
                        style = RenewalTheme.typography.titleSmall,
                        color = scheme.onSurface
                    )
                    Spacer(Modifier.height(Spacing.xxs))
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
                        style = RenewalTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.width(Spacing.xs))
                AppButton(
                    label = stringResource(R.string.open_label),
                    onClick = { onOpenItem(warning.item.id) },
                    style = AppButtonStyle.TEXT,
                    compact = true
                )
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
                color = scheme.onSurfaceVariant
            )
        } else {
            val totalText = compactCurrencyTotals(TrialGuard.totalRiseByCurrency(rises))
            if (totalText.isNotBlank()) {
                Text(
                    text = stringResource(R.string.price_rises_total, totalText),
                    style = RenewalTheme.typography.titleSmall,
                    color = scheme.error
                )
                Spacer(Modifier.height(Spacing.sm))
            }
            rises.forEachIndexed { index, rise ->
                if (index > 0) {
                    Spacer(Modifier.height(Spacing.xs))
                    HorizontalDivider(color = scheme.outlineVariant)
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
                            color = scheme.onSurface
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
                            color = scheme.onSurfaceVariant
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
                color = scheme.onSurfaceVariant
            )
        } else {
            val annualText = compactCurrencyTotals(summary.annualizedSavedByCurrency)
            if (annualText.isNotBlank()) {
                Text(
                    text = stringResource(R.string.cancelled_savings_annual, annualText),
                    style = RenewalTheme.typography.titleSmall,
                    color = scheme.primary
                )
                Spacer(Modifier.height(Spacing.xs))
            }
            Text(
                text = pluralStringResource(R.plurals.cancelled_count, summary.cancelledCount, summary.cancelledCount),
                style = RenewalTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant
            )
            val sinceText = compactCurrencyTotals(summary.savedSinceCancelByCurrency)
            if (sinceText.isNotBlank()) {
                Spacer(Modifier.height(Spacing.xs))
                Text(
                    text = stringResource(R.string.cancelled_savings_since, sinceText),
                    style = RenewalTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant
                )
            }
            if (summary.byReason.isNotEmpty()) {
                Spacer(Modifier.height(Spacing.sm))
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    summary.byReason.entries.sortedByDescending { it.value }.forEach { (key, count) ->
                        Text(
                            text = stringResource(R.string.cancel_reason_count, cancelReasonLabel(key), count),
                            style = RenewalTheme.typography.bodySmall,
                            color = scheme.onSurface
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
                color = scheme.onSurfaceVariant
            )
        } else {
            Text(
                text = pluralStringResource(R.plurals.payment_history_count, payments.size, payments.size),
                style = RenewalTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant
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
                            color = scheme.onSurface
                        )
                        Spacer(Modifier.height(Spacing.xxs))
                        Text(
                            text = formatTimestamp(record.paidAtEpochMs),
                            style = RenewalTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(Spacing.sm))
                    Text(
                        text = MoneyUtils.format(record.amountMinor, record.currencyCode),
                        style = RenewalTheme.typography.money,
                        color = scheme.onSurface,
                        textAlign = TextAlign.End
                    )
                }
                if (index != shownPayments.lastIndex) {
                    HorizontalDivider(color = scheme.outlineVariant)
                }
            }
            if (payments.size > 8) {
                val older = payments.size - 8
                Spacer(Modifier.height(Spacing.xs))
                Text(
                    text = pluralStringResource(R.plurals.payment_history_more, older, older),
                    style = RenewalTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant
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
                color = scheme.onSurfaceVariant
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
                color = scheme.onSurface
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
        icon = AppIcons.Share,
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
                color = scheme.onSurface,
                maxLines = 1,
                autoSize = TextAutoSize.StepBased(
                    minFontSize = 9.sp,
                    maxFontSize = 13.sp,
                    stepSize = 0.5.sp
                )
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
                        color = scheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(Spacing.sm))
                    Text(
                        text = MoneyUtils.format(slice.yearlyMinor, currency),
                        style = RenewalTheme.typography.money,
                        color = scheme.onSurface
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
            color = scheme.onSurfaceVariant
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
                color = scheme.onSurfaceVariant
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
                    colors.error.toColor()
                } else {
                    scheme.primary
                },
                progressColorEnd = scheme.secondary,
                contentDescription = description
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stringResource(R.string.percent_value, budget.percentUsed),
                        style = RenewalTheme.typography.titleLarge,
                        color = scheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.budget_amount_label),
                        style = RenewalTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant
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
                    color = scheme.onSurface
                )
                Spacer(Modifier.height(Spacing.xs))
                Text(
                    text = stringResource(R.string.forecast_empty),
                    style = RenewalTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant
                )
            } else {
                ForecastMonthsBlock(
                    forecast = forecast,
                    events = events,
                    today = today,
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
private fun ForecastMonthsBlock(
    forecast: BudgetGuardrail.Forecast,
    events: List<BudgetGuardrail.ChargeEvent>,
    today: LocalDate,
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
                color = scheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(Spacing.sm))
            Text(
                text = chargesLabel(forecast.eventCount),
                style = RenewalTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(Spacing.xxs))
        val forecastTotalText = MoneyUtils.format(forecast.totalMinor, forecast.currencyCode)
        Text(
            text = forecastTotalText,
            style = RenewalTheme.typography.moneyLarge,
            color = scheme.onSurface
        )
        Spacer(Modifier.height(Spacing.sm))
        MonthlyBarsChart(
            bars = bars,
            modifier = Modifier.fillMaxWidth(),
            height = 132.dp,
            contentDescription = stringResource(
                R.string.a11y_monthly_bars_summary,
                forecastTotalText,
                forecast.days
            ),
            valueFormatter = { MoneyUtils.format(it, forecast.currencyCode) },
            onBarSelected = { index -> selectedIndex = if (index >= 0) index else 0 }
        )
        if (months.size > 1) {
            Spacer(Modifier.height(Spacing.xs))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = AppIcons.Info,
                    contentDescription = null,
                    tint = scheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(Spacing.xs))
                Text(
                    text = stringResource(R.string.forecast_tap_hint),
                    style = RenewalTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant
                )
            }
        }
        if (selectedMonth != null) {
            Spacer(Modifier.height(Spacing.md))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = selectedMonth.atDay(1).format(monthLong),
                    style = RenewalTheme.typography.titleSmall,
                    color = scheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(Spacing.xs))
                Text(
                    text = MoneyUtils.format(selectedEvents.sumOf { it.amountMinor }, forecast.currencyCode),
                    style = RenewalTheme.typography.money,
                    color = scheme.onSurface
                )
            }
            Spacer(Modifier.height(Spacing.xs))
            if (selectedEvents.isEmpty()) {
                Text(
                    text = stringResource(R.string.forecast_month_empty),
                    style = RenewalTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant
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
                                    color = scheme.onSurface,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(Modifier.height(Spacing.xxs))
                                Text(
                                    text = event.date.format(monthShort),
                                    style = RenewalTheme.typography.bodySmall,
                                    color = scheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                            Spacer(Modifier.width(Spacing.sm))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = event.item.name,
                                    style = RenewalTheme.typography.titleSmall,
                                    color = scheme.onSurface
                                )
                                Spacer(Modifier.height(Spacing.xxs))
                                Text(
                                    text = categoryLabel(event.item.category),
                                    style = RenewalTheme.typography.bodySmall,
                                    color = scheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.width(Spacing.xs))
                            Text(
                                text = MoneyUtils.format(event.amountMinor, event.currencyCode),
                                style = RenewalTheme.typography.money,
                                color = scheme.onSurface
                            )
                            Icon(
                                imageVector = AppIcons.ChevronRight,
                                contentDescription = null,
                                tint = scheme.onSurfaceVariant,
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
