package com.app.myapplication.domain

import com.app.myapplication.data.RenewalItem
import java.time.LocalDate

/**
 * Cancellation reason keys and savings calculations. Pure JVM logic so it stays unit-testable
 * and language-independent (UI maps stable reason keys to localized strings).
 */
object CancellationSavings {

    const val REASON_TOO_EXPENSIVE = "TOO_EXPENSIVE"
    const val REASON_NOT_USED = "NOT_USED"
    const val REASON_TRIAL_ENDED = "TRIAL_ENDED"
    const val REASON_SWITCHED = "SWITCHED"
    const val REASON_OTHER = "OTHER"

    val ALL_REASONS: List<String> = listOf(
        REASON_TOO_EXPENSIVE,
        REASON_NOT_USED,
        REASON_TRIAL_ENDED,
        REASON_SWITCHED,
        REASON_OTHER
    )

    data class Summary(
        val cancelledCount: Int,
        val annualizedSavedByCurrency: Map<String, Long>,
        val savedSinceCancelByCurrency: Map<String, Long>,
        val byReason: Map<String, Int>
    ) {
        val hasSavings: Boolean get() = annualizedSavedByCurrency.values.any { it > 0L }
    }

    /** Compute annualized run-rate saved and estimated savings since cancellation date. */
    fun summarize(items: List<RenewalItem>, today: LocalDate = LocalDate.now()): Summary {
        val cancelled = items.filter { it.isCancelled }
        if (cancelled.isEmpty()) {
            return Summary(0, emptyMap(), emptyMap(), emptyMap())
        }
        val annualized = mutableMapOf<String, Long>()
        val sinceCancel = mutableMapOf<String, Long>()
        val reasons = mutableMapOf<String, Int>()
        for (item in cancelled) {
            item.cancelReason?.takeIf { it in ALL_REASONS }?.let { key ->
                reasons[key] = (reasons[key] ?: 0) + 1
            }
            if (item.costMinor <= 0L) continue
            val yearly = SpendCalculator.yearlyEquivalent(item.copy(isActive = true))
            if (yearly > 0L) {
                annualized[item.currencyCode] = (annualized[item.currencyCode] ?: 0L) + yearly
            }
            val avoided = savedSinceCancellation(item, today)
            if (avoided > 0L) {
                sinceCancel[item.currencyCode] = (sinceCancel[item.currencyCode] ?: 0L) + avoided
            }
        }
        return Summary(
            cancelledCount = cancelled.size,
            annualizedSavedByCurrency = annualized.toSortedMap(),
            savedSinceCancelByCurrency = sinceCancel.toSortedMap(),
            byReason = reasons
        )
    }

    /** Estimate charges avoided between `item.cancelledAtEpochDay` and [today]. */
    fun savedSinceCancellation(item: RenewalItem, today: LocalDate = LocalDate.now()): Long {
        val cancelledDay = item.cancelledAtEpochDay ?: return 0L
        if (item.costMinor <= 0L) return 0L
        val cancelledDate = LocalDate.ofEpochDay(cancelledDay)
        if (cancelledDate.isAfter(today)) return 0L
        if (item.recurrence == Recurrence.ONE_TIME) {
            val due = item.nextRenewalDate
            return if (!due.isBefore(cancelledDate) && !due.isAfter(today)) item.costMinor else 0L
        }
        var date = item.nextRenewalDate
        // Start from the first occurrence on or after cancellation.
        var guard = 0
        while (date.isBefore(cancelledDate) && guard < 1000) {
            date = RenewalAnchor.advance(item, date) ?: break
            guard++
        }
        var cycles = 0L
        while (!date.isAfter(today) && guard < 1500) {
            cycles++
            date = RenewalAnchor.advance(item, date) ?: break
            guard++
        }
        return cycles * item.costMinor
    }
}
