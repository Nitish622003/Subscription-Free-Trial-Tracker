package com.app.myapplication.domain

import com.app.myapplication.data.RenewalItem
import java.time.LocalDate

/**
 * Day-of-month anchoring for monthly and yearly renewals.
 *
 * Without an anchor, a Jan 31 monthly item drifts to Feb 28 and then stays on the 28th
 * forever. Anchoring restores the intended day whenever the target month is long enough,
 * and only falls back to month end when it is not.
 */
object RenewalAnchor {

    /**
     * The day-of-month the user originally meant for this item.
     *
     * Uses [RenewalItem.startDate]'s day-of-month only when [RenewalItem.nextRenewalDate]
     * is clamped to the end of a shorter month (e.g. a Jan 31 item landing on Feb 28,
     * or a Feb 29 yearly item landing on Feb 28 in a non-leap year). Otherwise honours
     * [RenewalItem.nextRenewalDate]'s own day-of-month so edited or snoozed billing dates
     * do not jump back to the original start day.
     */
    fun anchorDay(item: RenewalItem): Int {
        val startDay = item.startDate.dayOfMonth
        val nextDate = item.nextRenewalDate
        val clampedToMonthEnd = nextDate.dayOfMonth == nextDate.lengthOfMonth() && startDay > nextDate.dayOfMonth
        return if (clampedToMonthEnd) startDay else nextDate.dayOfMonth
    }

    /** Next occurrence of [from] for [item], honouring its anchor day. */
    fun advance(item: RenewalItem, from: LocalDate): LocalDate? =
        DateUtils.advance(from, item.recurrence, item.customDays, anchorDay(item))

    /** Roll [from] forward until strictly after [reference], honouring the anchor day. */
    fun rollForward(item: RenewalItem, from: LocalDate, reference: LocalDate = LocalDate.now()): LocalDate {
        if (item.recurrence == Recurrence.ONE_TIME) return from
        var current = from
        var guard = 0
        while (!current.isAfter(reference) && guard < 1000) {
            current = advance(item, current) ?: break
            guard++
        }
        return current
    }
}
