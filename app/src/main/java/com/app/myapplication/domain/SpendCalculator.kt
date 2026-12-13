package com.app.myapplication.domain

import com.app.myapplication.data.RenewalItem
import java.time.LocalDate

/**
 * Pure aggregation over renewal items. Money is minor units; totals are grouped per currency
 * (no FX conversion in v1) so numbers are never misleading.
 */
object SpendCalculator {

    data class CurrencyTotals(
        val currencyCode: String,
        val activeCount: Int,
        val monthlyMinor: Long,
        val yearlyMinor: Long,
        val next30DaysMinor: Long
    )

    fun monthlyEquivalent(item: RenewalItem): Long {
        if (!item.isActive) return 0L
        if (item.costMinor == 0L) return 0L
        return when (item.recurrence) {
            Recurrence.WEEKLY -> item.costMinor * 52L / 12L
            Recurrence.MONTHLY -> item.costMinor
            Recurrence.YEARLY -> item.costMinor / 12L
            Recurrence.CUSTOM_DAYS -> {
                val days = item.customDays?.toLong()?.coerceAtLeast(1L) ?: 30L
                item.costMinor * 30L / days
            }
            Recurrence.ONE_TIME -> 0L
        }
    }

    fun yearlyEquivalent(item: RenewalItem): Long {
        if (!item.isActive) return 0L
        if (item.costMinor == 0L) return 0L
        return when (item.recurrence) {
            Recurrence.WEEKLY -> item.costMinor * 52L
            Recurrence.MONTHLY -> item.costMinor * 12L
            Recurrence.YEARLY -> item.costMinor
            Recurrence.CUSTOM_DAYS -> {
                val days = item.customDays?.toLong()?.coerceAtLeast(1L) ?: 30L
                item.costMinor * 365L / days
            }
            Recurrence.ONE_TIME -> 0L
        }
    }

    fun totals(all: List<RenewalItem>, today: LocalDate = LocalDate.now()): List<CurrencyTotals> {
        val active = all.filter { it.isActive }
        return active.groupBy { it.currencyCode }.map { (code, items) ->
            val next30 = items.filter {
                val d = DateUtils.daysUntil(it.nextRenewalDate, today)
                d in 0..30
            }.sumOf { it.costMinor }
            CurrencyTotals(
                currencyCode = code,
                activeCount = items.size,
                monthlyMinor = items.sumOf { monthlyEquivalent(it) },
                yearlyMinor = items.sumOf { yearlyEquivalent(it) },
                next30DaysMinor = next30
            )
        }.sortedByDescending { it.monthlyMinor }
    }

    fun byCategory(all: List<RenewalItem>): Map<RenewalCategory, Long> =
        all.filter { it.isActive }.groupBy { it.category }
            .mapValues { (_, v) -> v.sumOf { monthlyEquivalent(it) } }
}