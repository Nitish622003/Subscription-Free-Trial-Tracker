package com.app.myapplication.domain

import com.app.myapplication.data.RenewalItem
import java.time.LocalDate

/**
 * Trial and price-rise warnings. Pure JVM logic so the highest value alerts in the
 * app stay unit testable.
 */
object TrialGuard {

    data class TrialWarning(
        val item: RenewalItem,
        val daysLeft: Long,
        val convertsToMinor: Long
    )

    /**
     * Active trials ending inside [withinDays]. Sorted soonest first.
     * Trials with no cost are included because they still convert.
     */
    fun trialsEndingSoon(
        items: List<RenewalItem>,
        withinDays: Int = 7,
        today: LocalDate = LocalDate.now()
    ): List<TrialWarning> = items
        .asSequence()
        .filter { it.isActive && it.category == RenewalCategory.TRIAL }
        .map { item ->
            TrialWarning(
                item = item,
                daysLeft = DateUtils.daysUntil(LocalDate.ofEpochDay(item.nextRenewalEpochDay), today),
                convertsToMinor = item.costMinor
            )
        }
        .filter { it.daysLeft in 0..withinDays.toLong() }
        .sortedBy { it.daysLeft }
        .toList()

    /** Total that converts today or later inside the window, per currency. */
    fun exposureByCurrency(warnings: List<TrialWarning>): Map<String, Long> =
        warnings.filter { it.convertsToMinor > 0L }
            .groupBy { it.item.currencyCode }
            .mapValues { (_, list) -> list.sumOf { it.convertsToMinor } }

    data class PriceRise(val itemId: Long, val name: String, val currencyCode: String, val deltaMinor: Long, val percent: Double?)

    /** Items whose latest recorded price is above the first recorded price. */
    fun priceRises(
        items: List<RenewalItem>,
        summaries: List<PriceChange.Summary>
    ): List<PriceRise> {
        val byId = items.associateBy { it.id }
        return summaries.asSequence()
            .mapNotNull { summary ->
                val item = byId[summary.itemId] ?: return@mapNotNull null
                if (!item.isActive || summary.firstChangeMinor <= 0L) return@mapNotNull null
                PriceRise(item.id, item.name, item.currencyCode, summary.firstChangeMinor, summary.percentChangeFromFirst)
            }
            .sortedByDescending { it.deltaMinor }
            .toList()
    }

    fun totalRiseByCurrency(rises: List<PriceRise>): Map<String, Long> =
        rises.groupBy { it.currencyCode }.mapValues { (_, list) -> list.sumOf { it.deltaMinor } }
}
