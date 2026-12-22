package com.app.myapplication.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.app.myapplication.R
import com.app.myapplication.domain.AnnualReport
import com.app.myapplication.domain.BudgetGuardrail
import com.app.myapplication.domain.BudgetStatus
import com.app.myapplication.domain.CancellationSavings
import com.app.myapplication.domain.ExcelExport
import com.app.myapplication.domain.MoneyUtils
import com.app.myapplication.domain.PriceChange
import com.app.myapplication.domain.ShareReport
import com.app.myapplication.domain.SpendCalculator
import com.app.myapplication.domain.TrialGuard
import com.app.myapplication.ui.AppViewModel
import com.app.myapplication.ui.UiMessage
import com.app.myapplication.ui.design.charts.BarDatum
import com.app.myapplication.ui.design.charts.BudgetGauge
import com.app.myapplication.ui.design.charts.CategoryDonutChart
import com.app.myapplication.ui.design.charts.CategorySpendRow
import com.app.myapplication.ui.design.charts.DonutSlice
import com.app.myapplication.ui.design.charts.ForecastChart
import com.app.myapplication.ui.design.charts.ForecastSeries
import com.app.myapplication.ui.design.charts.MonthlyBarsChart
import com.app.myapplication.ui.design.charts.buildForecastBuckets
import com.app.myapplication.ui.design.components.AppButton
import com.app.myapplication.ui.design.components.AppButtonStyle
import com.app.myapplication.ui.design.components.AppChip
import com.app.myapplication.ui.design.components.SectionTitle
import com.app.myapplication.ui.design.components.categoryLabel
import com.app.myapplication.ui.design.components.chargesLabel
import com.app.myapplication.ui.design.components.compactCurrencyTotals
import com.app.myapplication.ui.design.components.daysLabel
import com.app.myapplication.ui.design.components.formatDate
import com.app.myapplication.ui.design.components.rememberDateFormatter
import com.app.myapplication.ui.design.effects.GlassCard
import com.app.myapplication.ui.design.effects.GlassTopBar
import com.app.myapplication.ui.design.effects.HeroSurface
import com.app.myapplication.ui.design.effects.glassSurface
import com.app.myapplication.ui.design.icons.AppIcons
import com.app.myapplication.ui.design.theme.AppTheme
import com.app.myapplication.ui.design.theme.ensureContrast
import com.app.myapplication.ui.design.theme.Layout
import com.app.myapplication.ui.design.theme.dockClearanceWithInsets
import com.app.myapplication.ui.design.theme.Spacing
import com.app.myapplication.ui.design.theme.toColor
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.YearMonth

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
    hazeState: HazeState? = null
) {
    val items by vm.items.collectAsState()
    var days by rememberSaveable { mutableIntStateOf(90) }
    val tokens = AppTheme.tokens

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(
                start = Spacing.lg,
                end = Spacing.lg,
                top = Spacing.lg,
                bottom = dockClearanceWithInsets()
            )
    ) {
        if (onBack != null) {
            GlassTopBar(
                hazeState = hazeState,
                title = stringResource(R.string.insights_title),
                onBack = onBack,
                backContentDescription = stringResource(R.string.back_label)
            )
            Spacer(Modifier.height(Spacing.md))
        } else {
            Text(
                text = stringResource(R.string.insights_title),
                style = AppTheme.type.displaySmall,
                color = tokens.onBackground.toColor()
            )
        }
        Spacer(Modifier.height(Spacing.xxs))
        val windowLabelRes = forecastWindows.firstOrNull { it.first == days }?.second ?: R.string.forecast_title
        Text(
            text = stringResource(windowLabelRes),
            style = AppTheme.type.bodySmall,
            color = tokens.muted.toColor()
        )
        Spacer(Modifier.height(Spacing.md))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            forecastWindows.forEach { (value, labelRes) ->
                AppChip(
                    label = stringResource(labelRes),
                    selected = days == value,
                    onClick = { days = value }
                )
            }
        }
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
private fun ForecastSection(items: List<com.app.myapplication.data.RenewalItem>, days: Int) {
    val tokens = AppTheme.tokens
    val forecast = BudgetGuardrail.forecast(items, days = days)
    if (forecast == null || forecast.eventCount == 0) {
        GlassCard(hazeState = null, modifier = Modifier.fillMaxWidth(), shape = AppTheme.shapes.lgShape) {
            Text(
                text = stringResource(R.string.forecast_empty_window),
                style = AppTheme.type.bodyMedium,
                color = tokens.muted.toColor()
            )
        }
        return
    }
    val today = remember { LocalDate.now() }
    val buckets = remember(items, days, forecast.currencyCode, today) {
        buildForecastBuckets(items, forecast.currencyCode, days, today)
    }
    val seriesSource = remember(items, days, forecast.currencyCode, today) {
        com.app.myapplication.domain.RenewalCategory.entries.mapNotNull { category ->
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
                tokens.categoryColor(category.name),
                tokens.heroStart,
                3f
            ).toColor(),
            values = values
        )
    }
    HeroSurface(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(Spacing.lg)) {
            // The localized template ("<amount> due") is kept intact for grammar, but only the
            // amount renders at hero size - the surrounding words use the small type role so
            // the number reads as one figure instead of a giant sentence.
            val amountText = MoneyUtils.format(forecast.totalMinor, forecast.currencyCode)
            val dueTemplate = stringResource(R.string.forecast_due, amountText)
            val smallStyle = SpanStyle(
                fontSize = AppTheme.type.bodySmall.fontSize,
                fontWeight = AppTheme.type.bodySmall.fontWeight,
                letterSpacing = AppTheme.type.bodySmall.letterSpacing,
                color = tokens.onHeroMuted.toColor()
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
                style = AppTheme.type.moneyHero,
                color = tokens.onHero.toColor()
            )
            Spacer(Modifier.height(Spacing.xs))
            Text(
                text = chargesLabel(forecast.eventCount),
                style = AppTheme.type.bodyMedium,
                color = tokens.onHeroMuted.toColor()
            )
            if (buckets.isNotEmpty()) {
                Spacer(Modifier.height(Spacing.md))
                ForecastChart(
                    buckets = buckets,
                    modifier = Modifier.fillMaxWidth(),
                    lineColor = tokens.onHero.toColor(),
                    fillColor = tokens.auroraA.toColor(),
                    labelColor = tokens.onHeroMuted.toColor(),
                    valueFormatter = { MoneyUtils.format(it, forecast.currencyCode) },
                    series = series
                )
            }
        }
    }
}

@Composable
private fun TrialGuardSection(vm: AppViewModel, onOpenItem: (Long) -> Unit, withinDays: Int = 7) {
    val items by vm.items.collectAsState()
    val warnings = TrialGuard.trialsEndingSoon(items, withinDays)
    val exposure = TrialGuard.exposureByCurrency(warnings)
    val tokens = AppTheme.tokens
    SectionTitle(title = stringResource(R.string.trial_guard_title))
    Spacer(Modifier.height(Spacing.xs))
    if (warnings.isEmpty()) {
        GlassCard(hazeState = null, modifier = Modifier.fillMaxWidth(), shape = AppTheme.shapes.lgShape) {
            Text(
                text = stringResource(R.string.trial_guard_empty, withinDays),
                style = AppTheme.type.bodyMedium,
                color = tokens.muted.toColor()
            )
        }
        return
    }
    GlassCard(hazeState = null, modifier = Modifier.fillMaxWidth(), shape = AppTheme.shapes.xlShape) {
        val exposureText = compactCurrencyTotals(exposure)
        if (exposureText.isNotBlank()) {
            Text(
                text = stringResource(R.string.trial_guard_total, exposureText),
                style = AppTheme.type.titleSmall,
                color = tokens.onSurface.toColor()
            )
            Spacer(Modifier.height(Spacing.sm))
        }
        warnings.forEach { warning ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .glassSurface(hazeState = null, shape = AppTheme.shapes.mdShape)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = AppIcons.Alarm,
                    contentDescription = null,
                    tint = tokens.error.toColor(),
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = warning.item.name,
                        style = AppTheme.type.titleSmall,
                        color = tokens.onSurface.toColor(),
                        maxLines = 1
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
                        style = AppTheme.type.bodySmall,
                        color = tokens.muted.toColor()
                    )
                }
                AppButton(
                    label = stringResource(R.string.open_label),
                    onClick = { onOpenItem(warning.item.id) },
                    style = AppButtonStyle.TEXT,
                    compact = true
                )
            }
            Spacer(Modifier.height(Spacing.xs))
        }
    }
}

@Composable
private fun PriceRisesSection(vm: AppViewModel, onOpenItem: (Long) -> Unit) {
    val items by vm.items.collectAsState()
    val summaries by produceState(initialValue = emptyList<PriceChange.Summary>(), items) {
        value = withContext(Dispatchers.IO) {
            items.mapNotNull { item -> runCatching { vm.loadPriceSummary(item.id) }.getOrNull() }
        }
    }
    val rises = TrialGuard.priceRises(items, summaries)
    val tokens = AppTheme.tokens
    SectionTitle(title = stringResource(R.string.price_rises_title))
    Spacer(Modifier.height(Spacing.xs))
    GlassCard(hazeState = null, modifier = Modifier.fillMaxWidth(), shape = AppTheme.shapes.lgShape) {
        if (rises.isEmpty()) {
            Text(
                text = stringResource(R.string.price_rises_empty),
                style = AppTheme.type.bodyMedium,
                color = tokens.muted.toColor()
            )
        } else {
            val totalText = compactCurrencyTotals(TrialGuard.totalRiseByCurrency(rises))
            if (totalText.isNotBlank()) {
                Text(
                    text = stringResource(R.string.price_rises_total, totalText),
                    style = AppTheme.type.titleSmall,
                    color = tokens.error.toColor()
                )
                Spacer(Modifier.height(Spacing.sm))
            }
            rises.forEach { rise ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = Spacing.xs),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = rise.name,
                            style = AppTheme.type.bodyMedium,
                            color = tokens.onSurface.toColor(),
                            maxLines = 1
                        )
                        Spacer(Modifier.height(Spacing.xxs))
                        Text(
                            text = stringResource(
                                R.string.price_rises_row,
                                MoneyUtils.format(rise.deltaMinor, rise.currencyCode),
                                rise.percent?.let { String.format(java.util.Locale.getDefault(), "%.0f%%", it) } ?: ""
                            ),
                            style = AppTheme.type.bodySmall,
                            color = tokens.muted.toColor(),
                            maxLines = 1
                        )
                    }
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
    val items by vm.items.collectAsState()
    val summary = remember(items) { CancellationSavings.summarize(items) }
    val tokens = AppTheme.tokens
    SectionTitle(title = stringResource(R.string.cancelled_savings_title))
    Spacer(Modifier.height(Spacing.xs))
    GlassCard(hazeState = null, modifier = Modifier.fillMaxWidth(), shape = AppTheme.shapes.lgShape) {
        if (summary.cancelledCount == 0) {
            Text(
                text = stringResource(R.string.cancelled_savings_empty),
                style = AppTheme.type.bodyMedium,
                color = tokens.muted.toColor()
            )
        } else {
            val annualText = compactCurrencyTotals(summary.annualizedSavedByCurrency)
            if (annualText.isNotBlank()) {
                Text(
                    text = stringResource(R.string.cancelled_savings_annual, annualText),
                    style = AppTheme.type.titleSmall,
                    color = tokens.primary.toColor()
                )
                Spacer(Modifier.height(Spacing.xs))
            }
            Text(
                text = pluralStringResource(R.plurals.cancelled_count, summary.cancelledCount, summary.cancelledCount),
                style = AppTheme.type.bodySmall,
                color = tokens.muted.toColor()
            )
            val sinceText = compactCurrencyTotals(summary.savedSinceCancelByCurrency)
            if (sinceText.isNotBlank()) {
                Spacer(Modifier.height(Spacing.xs))
                Text(
                    text = stringResource(R.string.cancelled_savings_since, sinceText),
                    style = AppTheme.type.bodySmall,
                    color = tokens.muted.toColor()
                )
            }
            if (summary.byReason.isNotEmpty()) {
                Spacer(Modifier.height(Spacing.sm))
                summary.byReason.entries.sortedByDescending { it.value }.forEach { (key, count) ->
                    Text(
                        text = cancelReasonLabel(key) + " \u00B7 " + count,
                        style = AppTheme.type.bodySmall,
                        color = tokens.onSurface.toColor()
                    )
                }
            }
        }
    }
}

@Composable
private fun PaymentHistorySection(vm: AppViewModel) {
    val payments by vm.payments.collectAsState()
    val tokens = AppTheme.tokens
    val formatTimestamp = rememberPaymentTimestampFormatter()
    SectionTitle(title = stringResource(R.string.payment_history_title))
    Spacer(Modifier.height(Spacing.xs))
    GlassCard(hazeState = null, modifier = Modifier.fillMaxWidth(), shape = AppTheme.shapes.lgShape) {
        if (payments.isEmpty()) {
            Text(
                text = stringResource(R.string.payment_history_empty),
                style = AppTheme.type.bodySmall,
                color = tokens.muted.toColor()
            )
        } else {
            Text(
                text = pluralStringResource(R.plurals.payment_history_count, payments.size, payments.size),
                style = AppTheme.type.bodySmall,
                color = tokens.muted.toColor()
            )
            Spacer(Modifier.height(Spacing.xs))
            payments.take(8).forEachIndexed { index, record ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = record.itemName,
                            style = AppTheme.type.titleSmall,
                            color = tokens.onSurface.toColor(),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = formatTimestamp(record.paidAtEpochMs),
                            style = AppTheme.type.bodySmall,
                            color = tokens.muted.toColor()
                        )
                    }
                    Spacer(Modifier.width(Spacing.sm))
                    Text(
                        text = MoneyUtils.format(record.amountMinor, record.currencyCode),
                        style = AppTheme.type.money,
                        color = tokens.onSurface.toColor(),
                        textAlign = TextAlign.End
                    )
                }
                if (index != payments.take(8).lastIndex) {
                    HorizontalDivider(color = tokens.outlineSoft.toColor())
                }
            }
            if (payments.size > 8) {
                val older = payments.size - 8
                Spacer(Modifier.height(Spacing.xs))
                Text(
                    text = pluralStringResource(R.plurals.payment_history_more, older, older),
                    style = AppTheme.type.bodySmall,
                    color = tokens.muted.toColor()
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
    val items by vm.items.collectAsState()
    val totals by vm.totals.collectAsState()
    val budgetMinor by vm.settings.monthlyBudgetMinor.collectAsState(initial = 0L)
    val tokens = AppTheme.tokens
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
    GlassCard(hazeState = null, modifier = Modifier.fillMaxWidth(), shape = AppTheme.shapes.xlShape) {
        if (byCategory.isEmpty()) {
            Text(
                text = stringResource(R.string.stats_no_paid),
                style = AppTheme.type.bodySmall,
                color = tokens.muted.toColor()
            )
        } else {
            val max = byCategory.values.maxOrNull() ?: 1L
            val currency = totals.firstOrNull()?.currencyCode ?: "USD"
            byCategory.entries.sortedByDescending { it.value }.forEach { entry ->
                CategorySpendRow(
                    label = categoryLabel(entry.key),
                    amountText = stringResource(R.string.stats_per_month, MoneyUtils.format(entry.value, currency)),
                    fraction = entry.value.toFloat() / max.toFloat(),
                    color = tokens.categoryColor(entry.key.name).toColor()
                )
            }
        }
        val first = totals.firstOrNull()
        if (first != null) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.stats_next30, MoneyUtils.format(first.next30DaysMinor, first.currencyCode)),
                style = AppTheme.type.bodyMedium,
                color = tokens.onSurface.toColor()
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
private fun AnnualSection(vm: AppViewModel, items: List<com.app.myapplication.data.RenewalItem>) {
    val tokens = AppTheme.tokens
    val currency = remember(items) { AnnualReport.primaryCurrency(items) } ?: return
    val report = remember(items, currency) { AnnualReport.build(items, currency) }
    if (report.slices.isEmpty() || report.yearlyTotalMinor == 0L) return
    SectionTitle(title = stringResource(R.string.stats_yearly_by_category))
    Spacer(Modifier.height(Spacing.xs))
    GlassCard(hazeState = null, modifier = Modifier.fillMaxWidth(), shape = AppTheme.shapes.xlShape) {
        CategoryDonutChart(
            slices = report.slices.mapIndexed { index, slice ->
                DonutSlice(
                    label = categoryLabel(slice.category),
                    value = slice.yearlyMinor,
                    color = tokens.chartAt(index).toColor()
                )
            },
            modifier = Modifier
                .size(156.dp)
                .align(Alignment.CenterHorizontally),
            strokeWidth = 18.dp,
            contentDescription = stringResource(
                R.string.a11y_chart_summary,
                MoneyUtils.format(report.yearlyTotalMinor, currency)
            )
        ) {
            Text(
                text = MoneyUtils.format(report.yearlyTotalMinor, currency),
                style = AppTheme.type.money,
                color = tokens.onSurface.toColor(),
                maxLines = 1,
                autoSize = androidx.compose.foundation.text.TextAutoSize.StepBased(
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
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(tokens.chartAt(index).toColor())
                    )
                    Spacer(Modifier.width(Spacing.sm))
                    Text(
                        text = categoryLabel(slice.category),
                        style = AppTheme.type.bodyMedium,
                        color = tokens.onSurface.toColor(),
                        modifier = Modifier.weight(1f),
                        maxLines = 2
                    )
                    Spacer(Modifier.width(Spacing.sm))
                    Text(
                        text = MoneyUtils.format(slice.yearlyMinor, currency),
                        style = AppTheme.type.money,
                        color = tokens.onSurface.toColor(),
                        maxLines = 1
                    )
                }
            }
        }
        Spacer(Modifier.height(Spacing.sm))
        Text(
            text = stringResource(R.string.stats_per_year, MoneyUtils.format(report.yearlyTotalMinor, currency)) +
                (report.topItemName?.let { " \u00B7 " + stringResource(R.string.stats_biggest, it) } ?: ""),
            style = AppTheme.type.bodySmall,
            color = tokens.muted.toColor()
        )
    }
}

@Composable
private fun BudgetSection(
    vm: AppViewModel,
    items: List<com.app.myapplication.data.RenewalItem>,
    budgetMinor: Long,
    onOpenItem: (Long) -> Unit,
    onOpenSettings: (() -> Unit)?
) {
    val tokens = AppTheme.tokens
    val today = remember { LocalDate.now() }
    val budget = remember(items, budgetMinor, today) { BudgetGuardrail.stateFor(items, budgetMinor, today) }
    val forecast = remember(items, today) { BudgetGuardrail.forecast(items, days = 90, today = today) }
    val events = remember(items, today) { BudgetGuardrail.events(items, days = 90, today = today) }
    if (budget == null && forecast == null) return
    SectionTitle(title = stringResource(R.string.budget_section))
    Spacer(Modifier.height(Spacing.xs))
    GlassCard(hazeState = null, modifier = Modifier.fillMaxWidth(), shape = AppTheme.shapes.lgShape) {
        if (budget != null && budget.status == BudgetStatus.NO_BUDGET) {
            Text(
                text = stringResource(R.string.budget_no_budget_hint),
                style = AppTheme.type.bodyMedium,
                color = tokens.muted.toColor()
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
                BudgetStatus.OVER -> tokens.error.toColor()
                BudgetStatus.NEAR_LIMIT -> tokens.warning.toColor()
                else -> tokens.onSurface.toColor()
            }
            Text(text = statusText, style = AppTheme.type.titleSmall, color = statusColor)
            Spacer(Modifier.height(Spacing.sm))
            val description = stringResource(R.string.a11y_budget_progress, budget.percentUsed)
            BudgetGauge(
                progress = budget.percentUsed / 100f,
                modifier = Modifier
                    .size(132.dp)
                    .align(Alignment.CenterHorizontally)
                    .semantics { contentDescription = description },
                progressColor = if (budget.status == BudgetStatus.OVER) tokens.error.toColor() else tokens.primary.toColor(),
                progressColorEnd = tokens.secondary.toColor()
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = budget.percentUsed.toString() + "%",
                        style = AppTheme.type.titleLarge,
                        color = tokens.onSurface.toColor()
                    )
                    Text(
                        text = stringResource(R.string.budget_amount_label),
                        style = AppTheme.type.labelSmall,
                        color = tokens.muted.toColor()
                    )
                }
            }
            Spacer(Modifier.height(Spacing.sm))
            Text(
                text = if (budget.status == BudgetStatus.OVER) {
                    stringResource(R.string.budget_status_over_plain, MoneyUtils.format(budget.overByMinor, budget.currencyCode))
                } else {
                    stringResource(R.string.budget_remaining, MoneyUtils.format(budget.remainingMinor, budget.currencyCode))
                },
                style = AppTheme.type.bodySmall,
                color = if (budget.status == BudgetStatus.OVER) tokens.error.toColor() else tokens.muted.toColor()
            )
        }
        if (forecast != null) {
            Spacer(Modifier.height(Spacing.md))
            if (forecast.eventCount == 0) {
                Text(
                    text = stringResource(R.string.forecast_title),
                    style = AppTheme.type.titleSmall,
                    color = tokens.onSurface.toColor()
                )
                Spacer(Modifier.height(Spacing.xs))
                Text(
                    text = stringResource(R.string.forecast_empty),
                    style = AppTheme.type.bodyMedium,
                    color = tokens.muted.toColor()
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
    val tokens = AppTheme.tokens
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
        // One type scale for the whole block: 18sp headline (total), 15sp titleSmall for every
        // primary line (month header + amount, item name, day number, row amount), 13sp
        // bodySmall muted for every secondary line (charge count, tap hint, month abbreviation
        // under the day, category) and 12sp labelSmall for chart axis labels only. The day and
        // name columns share the same two-line structure so their baselines line up.
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.forecast_title),
                style = AppTheme.type.titleSmall,
                color = tokens.onSurface.toColor(),
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(Spacing.sm))
            Text(
                text = chargesLabel(forecast.eventCount),
                style = AppTheme.type.bodySmall,
                color = tokens.muted.toColor(),
                maxLines = 1
            )
        }
        Spacer(Modifier.height(Spacing.xxs))
        Text(
            text = MoneyUtils.format(forecast.totalMinor, forecast.currencyCode),
            style = AppTheme.type.headlineSmall,
            color = tokens.onSurface.toColor()
        )
        Spacer(Modifier.height(Spacing.sm))
        MonthlyBarsChart(
            bars = bars,
            modifier = Modifier.fillMaxWidth(),
            height = 132.dp,
            contentDescription = stringResource(
                R.string.a11y_chart_summary,
                MoneyUtils.format(forecast.totalMinor, forecast.currencyCode)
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
                    tint = tokens.muted.toColor(),
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(Spacing.xs))
                Text(
                    text = stringResource(R.string.forecast_tap_hint),
                    style = AppTheme.type.bodySmall,
                    color = tokens.muted.toColor()
                )
            }
        }
        if (selectedMonth != null) {
            Spacer(Modifier.height(Spacing.md))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = selectedMonth.atDay(1).format(monthLong),
                    style = AppTheme.type.titleSmall,
                    color = tokens.onSurface.toColor(),
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = MoneyUtils.format(selectedEvents.sumOf { it.amountMinor }, forecast.currencyCode),
                    style = AppTheme.type.money,
                    color = tokens.onSurface.toColor()
                )
            }
            Spacer(Modifier.height(Spacing.xs))
            if (selectedEvents.isEmpty()) {
                Text(
                    text = stringResource(R.string.forecast_month_empty),
                    style = AppTheme.type.bodySmall,
                    color = tokens.muted.toColor()
                )
            } else {
                selectedEvents.forEach { event ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(AppTheme.shapes.mdShape)
                            .clickable { onOpenItem(event.item.id) }
                            .padding(horizontal = Spacing.xs, vertical = Spacing.sm),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.width(46.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = event.date.format(dayNumber),
                                style = AppTheme.type.titleSmall,
                                color = tokens.onSurface.toColor(),
                                maxLines = 1
                            )
                            Spacer(Modifier.height(Spacing.xxs))
                            Text(
                                text = event.date.format(monthShort),
                                style = AppTheme.type.bodySmall,
                                color = tokens.muted.toColor(),
                                maxLines = 1
                            )
                        }
                        Spacer(Modifier.width(Spacing.sm))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = event.item.name,
                                style = AppTheme.type.titleSmall,
                                color = tokens.onSurface.toColor(),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(Spacing.xxs))
                            Text(
                                text = categoryLabel(event.item.category),
                                style = AppTheme.type.bodySmall,
                                color = tokens.muted.toColor(),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(Spacing.xs))
                        Text(
                            text = MoneyUtils.format(event.amountMinor, event.currencyCode),
                            style = AppTheme.type.money,
                            color = tokens.onSurface.toColor(),
                            maxLines = 1
                        )
                        Icon(
                            imageVector = AppIcons.ChevronRight,
                            contentDescription = null,
                            tint = tokens.muted.toColor(),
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
