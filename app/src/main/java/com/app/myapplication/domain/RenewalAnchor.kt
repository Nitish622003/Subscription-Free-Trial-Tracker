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

    /**
     * Previous occurrence before [from] for [item], mirroring [advance] so schedules can be
     * walked backwards to build history (last year's charges) from the next renewal date.
     * Month-end/leap-day anchoring keeps Jan 31 -> Feb 28 -> Jan 31 and Feb 29 -> Feb 28 -> Feb 29.
     */
    fun retreat(item: RenewalItem, from: LocalDate): LocalDate? = when (item.recurrence) {
        Recurrence.WEEKLY -> from.minusWeeks(1)
        Recurrence.MONTHLY -> anchoredMonth(from.withDayOfMonth(1).minusMonths(1), anchorDay(item))
        Recurrence.YEARLY -> anchoredMonth(from.withDayOfMonth(1).minusYears(1), anchorDay(item))
        Recurrence.CUSTOM_DAYS -> from.minusDays((item.customDays ?: 30).toLong().coerceAtLeast(1))
        Recurrence.ONE_TIME -> null
    }

    private fun anchoredMonth(firstOfMonth: LocalDate, dayOfMonth: Int): LocalDate =
        firstOfMonth.withDayOfMonth(dayOfMonth.coerceIn(1, firstOfMonth.lengthOfMonth()))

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
