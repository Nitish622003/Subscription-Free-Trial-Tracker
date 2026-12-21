package com.app.myapplication.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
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
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.app.myapplication.R
import com.app.myapplication.domain.AnnualReport
import com.app.myapplication.domain.BudgetGuardrail
import com.app.myapplication.domain.BudgetStatus
import com.app.myapplication.domain.CancellationSavings
import com.app.myapplication.domain.MoneyUtils
import com.app.myapplication.domain.PriceChange
import com.app.myapplication.domain.ShareReport
import com.app.myapplication.domain.SpendCalculator
import com.app.myapplication.domain.TrialGuard
import com.app.myapplication.ui.AppViewModel
import com.app.myapplication.ui.design.charts.BudgetGauge
import com.app.myapplication.ui.design.charts.CategoryDonutChart
import com.app.myapplication.ui.design.charts.CategorySpendRow
import com.app.myapplication.ui.design.charts.DonutSlice
import com.app.myapplication.ui.design.charts.ForecastChart
import com.app.myapplication.ui.design.charts.ForecastSeries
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
import kotlinx.coroutines.withContext
import java.time.LocalDate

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
        }
        Text(
            text = stringResource(R.string.insights_title),
            style = AppTheme.type.displaySmall,
            color = tokens.onBackground.toColor()
        )
        Spacer(Modifier.height(Spacing.xs))
        Text(
            text = stringResource(R.string.forecast_title),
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
        StatsSection(vm = vm)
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
            Box(
                modifier = Modifier
                    .size(width = 34.dp, height = 4.dp)
                    .clip(AppTheme.shapes.pill)
                    .background(tokens.onHero.toColor().copy(alpha = 0.8f))
            )
            Spacer(Modifier.height(Spacing.sm))
            Text(
                text = stringResource(R.string.forecast_due, MoneyUtils.format(forecast.totalMinor, forecast.currencyCode)),
                style = AppTheme.type.displayMedium,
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
                    style = AppTheme.type.titleMedium,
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
private fun StatsSection(vm: AppViewModel) {
    val items by vm.items.collectAsState()
    val totals by vm.totals.collectAsState()
    val budgetMinor by vm.settings.monthlyBudgetMinor.collectAsState(initial = 0L)
    val tokens = AppTheme.tokens
    val context = LocalContext.current
    val recapSubject = stringResource(R.string.recap_subject)
    val recapChooserTitle = stringResource(R.string.recap_chooser_title)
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
    BudgetSection(vm = vm, items = items, budgetMinor = budgetMinor)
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
        Row(verticalAlignment = Alignment.CenterVertically) {
            CategoryDonutChart(
                slices = report.slices.mapIndexed { index, slice ->
                    DonutSlice(
                        label = categoryLabel(slice.category),
                        value = slice.yearlyMinor,
                        color = tokens.chartAt(index).toColor()
                    )
                },
                modifier = Modifier.size(118.dp),
                strokeWidth = 16.dp,
                contentDescription = stringResource(
                    R.string.a11y_chart_summary,
                    MoneyUtils.format(report.yearlyTotalMinor, currency)
                )
            ) {
                Text(
                    text = MoneyUtils.format(report.yearlyTotalMinor, currency),
                    style = AppTheme.type.labelMedium,
                    color = tokens.onSurface.toColor()
                )
            }
            Spacer(Modifier.width(Spacing.md))
            Column(modifier = Modifier.weight(1f)) {
                report.slices.forEachIndexed { index, slice ->
                    Row(
                        modifier = Modifier.padding(vertical = Spacing.xxs),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(tokens.chartAt(index).toColor())
                        )
                        Spacer(Modifier.width(Spacing.xs))
                        Text(
                            text = categoryLabel(slice.category),
                            style = AppTheme.type.bodyMedium,
                            color = tokens.onSurface.toColor(),
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            autoSize = androidx.compose.foundation.text.TextAutoSize.StepBased(
                                minFontSize = 9.sp,
                                maxFontSize = 14.sp,
                                stepSize = 0.5.sp
                            )
                        )
                        Spacer(Modifier.width(Spacing.xs))
                        Text(
                            text = MoneyUtils.format(slice.yearlyMinor, currency),
                            style = AppTheme.type.labelMedium,
                            color = tokens.onSurface.toColor()
                        )
                    }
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
private fun BudgetSection(vm: AppViewModel, items: List<com.app.myapplication.data.RenewalItem>, budgetMinor: Long) {
    val tokens = AppTheme.tokens
    val budget = remember(items, budgetMinor) { BudgetGuardrail.stateFor(items, budgetMinor) }
    val forecast = remember(items) { BudgetGuardrail.forecast(items, days = 90) }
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
            Text(
                text = stringResource(R.string.forecast_title),
                style = AppTheme.type.titleSmall,
                color = tokens.onSurface.toColor()
            )
            Spacer(Modifier.height(Spacing.xs))
            if (forecast.eventCount == 0) {
                Text(
                    text = stringResource(R.string.forecast_empty),
                    style = AppTheme.type.bodyMedium,
                    color = tokens.muted.toColor()
                )
            } else {
                Text(
                    text = stringResource(
                        R.string.forecast_line,
                        MoneyUtils.format(forecast.totalMinor, forecast.currencyCode),
                        forecast.eventCount
                    ),
                    style = AppTheme.type.bodyMedium,
                    color = tokens.muted.toColor()
                )
                if (forecast.firstName != null && forecast.firstDate != null) {
                    Spacer(Modifier.height(Spacing.xxs))
                    Text(
                        text = stringResource(R.string.forecast_first, forecast.firstName, forecast.firstDate.format(rememberDateFormatter())),
                        style = AppTheme.type.bodySmall,
                        color = tokens.muted.toColor()
                    )
                }
            }
        }
    }
}
