package com.app.myapplication.domain

import com.app.myapplication.data.RenewalItem
import java.time.LocalDate
import java.util.Locale

/** Pure text report builder for sharing ("My subscription spend" summary). No Android deps. */
object ShareReport {

    fun build(items: List<RenewalItem>, today: LocalDate = LocalDate.now(), locale: Locale = Locale.getDefault()): String {
        val active = items.filter { it.isActive }
        val totals = SpendCalculator.totals(active, today)
        val sb = StringBuilder()
        sb.append("My subscriptions — Renewals app\n")
        if (totals.isEmpty()) {
            sb.append("No active subscriptions tracked yet.")
            return sb.toString()
        }
        val primary = totals.first()
        sb.append("\nMonthly spend: ").append(MoneyUtils.format(primary.monthlyMinor, primary.currencyCode, locale)).append("\n")
        sb.append("Yearly spend: ").append(MoneyUtils.format(primary.yearlyMinor, primary.currencyCode, locale)).append("\n")
        sb.append("Due in next 30 days: ").append(MoneyUtils.format(primary.next30DaysMinor, primary.currencyCode, locale)).append("\n")
        sb.append("Active items: ").append(primary.activeCount).append("\n")
        if (totals.size > 1) {
            sb.append("\nOther currencies:\n")
            totals.drop(1).forEach { t ->
                sb.append("• ").append(t.currencyCode).append(" ")
                    .append(MoneyUtils.format(t.monthlyMinor, t.currencyCode, locale)).append("/month\n")
            }
        }
        val byCat = SpendCalculator.byCategory(active).filterValues { it > 0 }
        if (byCat.isNotEmpty()) {
            sb.append("\nBy category (monthly):\n")
            byCat.entries.sortedByDescending { it.value }.forEach { e ->
                sb.append("• ").append(e.key.label).append(": ")
                    .append(MoneyUtils.format(e.value, primary.currencyCode, locale)).append("\n")
            }
        }
        val upcoming = active.sortedBy { it.nextRenewalEpochDay }.take(5)
        if (upcoming.isNotEmpty()) {
            sb.append("\nComing up:\n")
            upcoming.forEach { item ->
                val d = LocalDate.ofEpochDay(item.nextRenewalEpochDay)
                sb.append("• ").append(item.name)
                if (item.costMinor > 0) sb.append(" — ").append(MoneyUtils.format(item.costMinor, item.currencyCode, locale))
                sb.append(" (").append(DateUtils.relativeLabel(DateUtils.daysUntil(d, today))).append(")\n")
            }
        }
        return sb.toString().trimEnd()
    }

    fun buildYearRecap(items: List<RenewalItem>, today: LocalDate = LocalDate.now(), locale: Locale = Locale.getDefault()): String {
        val primaryCurrency = AnnualReport.primaryCurrency(items, today)
        val sb = StringBuilder()
        sb.append("My Renewals year — ").append(today.year).append("\n")
        if (primaryCurrency == null) {
            sb.append("No active subscriptions tracked yet.")
            return sb.toString().trimEnd()
        }
        val report = AnnualReport.build(items, primaryCurrency)
        val forecast = BudgetGuardrail.forecast(items, days = 90, today = today)
        sb.append("\nYearly run-rate: ").append(MoneyUtils.format(report.yearlyTotalMinor, primaryCurrency, locale)).append("\n")
        sb.append("Monthly run-rate: ").append(MoneyUtils.format(report.monthlyTotalMinor, primaryCurrency, locale)).append("\n")
        sb.append("Active items: ").append(report.activeCount).append("\n")
        report.topItemName?.let { sb.append("Biggest subscription: ").append(it).append("\n") }
        if (forecast != null) {
            sb.append("Due in next 90 days: ").append(MoneyUtils.format(forecast.totalMinor, forecast.currencyCode, locale))
                .append(" (").append(forecast.eventCount).append(" charges)\n")
        }
        if (report.slices.isNotEmpty()) {
            sb.append("\nBy category (yearly):\n")
            report.slices.take(5).forEach { slice ->
                sb.append("• ").append(slice.category.label).append(": ")
                    .append(MoneyUtils.format(slice.yearlyMinor, primaryCurrency, locale)).append("\n")
            }
        }
        val savings = CancellationSavings.summarize(items, today)
        if (savings.cancelledCount > 0 && savings.hasSavings) {
            val savedText = savings.annualizedSavedByCurrency.entries
                .sortedByDescending { it.value }
                .joinToString(" · ") { (cur, minor) -> MoneyUtils.format(minor, cur, locale) }
            sb.append("\nSaved by cancelling (").append(savings.cancelledCount).append("): ")
                .append(savedText).append("/year\n")
        }
        return sb.toString().trimEnd()
    }
}
