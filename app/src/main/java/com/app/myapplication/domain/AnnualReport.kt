package com.app.myapplication.domain

import com.app.myapplication.data.RenewalItem
import java.time.LocalDate

/**
 * Pure annual aggregation for the stats chart + share card.
 * Buckets each active item's yearly-equivalent cost by category, per currency.
 */
object AnnualReport {

    data class CategorySlice(val category: RenewalCategory, val yearlyMinor: Long, val count: Int)
    data class Report(
        val currencyCode: String,
        val yearlyTotalMinor: Long,
        val monthlyTotalMinor: Long,
        val activeCount: Int,
        val slices: List<CategorySlice>,
        val topItemName: String?
    )

    fun build(items: List<RenewalItem>, currencyCode: String): Report {
        val inCurrency = items.filter { it.isActive && it.currencyCode == currencyCode }
        val yearlyByCat = inCurrency.groupBy { it.category }.map { (cat, group) ->
            CategorySlice(cat, group.sumOf { SpendCalculator.yearlyEquivalent(it) }, group.size)
        }.sortedByDescending { it.yearlyMinor }
        val top = inCurrency.maxByOrNull { SpendCalculator.yearlyEquivalent(it) }
        return Report(
            currencyCode = currencyCode,
            yearlyTotalMinor = inCurrency.sumOf { SpendCalculator.yearlyEquivalent(it) },
            monthlyTotalMinor = inCurrency.sumOf { SpendCalculator.monthlyEquivalent(it) },
            activeCount = inCurrency.size,
            slices = yearlyByCat,
            topItemName = top?.name
        )
    }

    /** Primary currency = the one with the highest yearly total (matches Home totals order). */
    fun primaryCurrency(items: List<RenewalItem>, today: LocalDate = LocalDate.now()): String? =
        SpendCalculator.totals(items, today).firstOrNull()?.currencyCode
}
