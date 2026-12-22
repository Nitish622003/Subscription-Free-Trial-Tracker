package com.app.myapplication.domain

import com.app.myapplication.data.RenewalItem
import java.time.LocalDate

/** Monthly budget status for the primary currency (no FX conversion, matching app totals). */
enum class BudgetStatus { NO_BUDGET, UNDER, NEAR_LIMIT, OVER }

/**
 * Pure budget + upcoming-cashflow maths so the guardrail is JVM-testable.
 * Budget is stored per app settings in the primary currency's minor units.
 */
object BudgetGuardrail {

    data class BudgetState(
        val currencyCode: String,
        val budgetMinor: Long,
        val monthlyMinor: Long,
        val remainingMinor: Long,
        val percentUsed: Int,
        val status: BudgetStatus,
        val overByMinor: Long
    )

    data class Forecast(
        val currencyCode: String,
        val days: Int,
        val totalMinor: Long,
        val eventCount: Int,
        val firstDate: LocalDate?,
        val firstName: String?,
        val largestName: String? = null,
        val largestMinor: Long = 0L,
        val largestDate: LocalDate? = null,
        val heaviestMonthStart: LocalDate? = null,
        val heaviestMonthMinor: Long = 0L
    )

    fun stateFor(items: List<RenewalItem>, budgetMinor: Long, today: LocalDate = LocalDate.now()): BudgetState? {
        val currency = AnnualReport.primaryCurrency(items, today) ?: return null
        val monthly = items.filter { it.isActive && it.currencyCode == currency }.sumOf { SpendCalculator.monthlyEquivalent(it) }
        val safeBudget = budgetMinor.coerceAtLeast(0L)
        val remaining = safeBudget - monthly
        val percent = if (safeBudget > 0L) (((monthly.toDouble() / safeBudget.toDouble()) * 100.0).toInt().coerceIn(0, Int.MAX_VALUE)) else 0
        val status = when {
            safeBudget <= 0L -> BudgetStatus.NO_BUDGET
            monthly > safeBudget -> BudgetStatus.OVER
            percent >= 80 -> BudgetStatus.NEAR_LIMIT
            else -> BudgetStatus.UNDER
        }
        return BudgetState(
            currencyCode = currency,
            budgetMinor = safeBudget,
            monthlyMinor = monthly,
            remainingMinor = remaining,
            percentUsed = percent,
            status = status,
            overByMinor = if (monthly > safeBudget) monthly - safeBudget else 0L
        )
    }

    data class ChargeEvent(val date: LocalDate, val item: RenewalItem) {
        val amountMinor: Long get() = item.costMinor
        val currencyCode: String get() = item.currencyCode
    }

    /**
     * Every individual upcoming charge for the primary currency within [days] from [today],
     * sorted by date then name. Shared by the forecast summary and the interactive month view.
     */
    fun events(items: List<RenewalItem>, days: Int = 90, today: LocalDate = LocalDate.now()): List<ChargeEvent> {
        val currency = AnnualReport.primaryCurrency(items, today) ?: return emptyList()
        val windowDays = days.coerceIn(1, 366)
        val end = today.plusDays(windowDays.toLong())
        val events = mutableListOf<ChargeEvent>()
        items.filter { it.isActive && it.currencyCode == currency && it.costMinor > 0L }.forEach { item ->
            var date = LocalDate.ofEpochDay(item.nextRenewalEpochDay)
            var guard = 0
            while (!date.isAfter(end) && guard < 400) {
                if (!date.isBefore(today)) events += ChargeEvent(date, item)
                val next = RenewalAnchor.advance(item, date) ?: break
                date = next
                guard++
            }
        }
        events.sortWith(compareBy<ChargeEvent> { it.date }.thenBy { it.item.name.lowercase() })
        return events
    }

    fun forecast(items: List<RenewalItem>, days: Int = 90, today: LocalDate = LocalDate.now()): Forecast? {
        val currency = AnnualReport.primaryCurrency(items, today) ?: return null
        val windowDays = days.coerceIn(1, 366)
        val chargeEvents = events(items, windowDays, today)
        val largest = chargeEvents.maxWithOrNull(
            compareBy<ChargeEvent> { it.item.costMinor }.thenBy { it.item.name.lowercase() }
        )
        val heaviestMonth = chargeEvents.groupBy { it.date.withDayOfMonth(1) }
            .entries.maxWithOrNull(compareBy<Map.Entry<LocalDate, List<ChargeEvent>>> { e -> e.value.sumOf { it.item.costMinor } }.thenBy { it.key })
        return Forecast(
            currencyCode = currency,
            days = windowDays,
            totalMinor = chargeEvents.sumOf { it.item.costMinor },
            eventCount = chargeEvents.size,
            firstDate = chargeEvents.firstOrNull()?.date,
            firstName = chargeEvents.firstOrNull()?.item?.name,
            largestName = largest?.item?.name,
            largestMinor = largest?.item?.costMinor ?: 0L,
            largestDate = largest?.date,
            heaviestMonthStart = heaviestMonth?.key,
            heaviestMonthMinor = heaviestMonth?.value?.sumOf { it.item.costMinor } ?: 0L
        )
    }

    fun hasBudget(budgetMinor: Long): Boolean = budgetMinor > 0L
}
