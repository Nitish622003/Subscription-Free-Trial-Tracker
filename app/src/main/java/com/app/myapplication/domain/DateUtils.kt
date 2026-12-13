package com.app.myapplication.domain

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * Pure date arithmetic for renewals. Kept Android-free so it is fully unit-testable on the JVM.
 */
object DateUtils {

    /** Days from [today] until [date] (negative if [date] is in the past). */
    fun daysUntil(date: LocalDate, today: LocalDate = LocalDate.now()): Long =
        ChronoUnit.DAYS.between(today, date)

    /**
     * Advance [from] by one recurrence period.
     * Returns null for ONE_TIME items (no next occurrence). Monthly/yearly use plusMonths/plusYears,
     * which clamp month-end (Jan 31 + 1 month -> Feb 28/29) automatically.
     */
    fun advance(from: LocalDate, recurrence: Recurrence, customDays: Int? = null): LocalDate? =
        when (recurrence) {
            Recurrence.WEEKLY -> from.plusWeeks(1)
            Recurrence.MONTHLY -> from.plusMonths(1)
            Recurrence.YEARLY -> from.plusYears(1)
            Recurrence.CUSTOM_DAYS -> from.plusDays((customDays ?: 30).toLong().coerceAtLeast(1))
            Recurrence.ONE_TIME -> null
        }

    /**
     * Roll [date] forward by whole recurrence periods until it is strictly after [reference].
     * Used when "mark paid" is tapped late, or when an overdue item is re-activated.
     * ONE_TIME items are returned unchanged. The guard bound prevents pathological loops.
     */
    fun rollForward(
        date: LocalDate,
        recurrence: Recurrence,
        customDays: Int? = null,
        reference: LocalDate = LocalDate.now()
    ): LocalDate {
        if (recurrence == Recurrence.ONE_TIME) return date
        var current = date
        var guard = 0
        while (!current.isAfter(reference) && guard < 1000) {
            current = advance(current, recurrence, customDays) ?: break
            guard++
        }
        return current
    }

    /**
     * Date a reminder for [renewalDate] should fire: [leadDays] before the date,
     * clamped to today so a reminder never lands in the past.
     */
    fun reminderDate(renewalDate: LocalDate, leadDays: Int, today: LocalDate = LocalDate.now()): LocalDate {
        val target = renewalDate.minusDays(leadDays.toLong().coerceAtLeast(0))
        return if (target.isBefore(today)) today else target
    }

    /** Human-friendly label for list badges. */
    fun relativeLabel(days: Long): String = when {
        days < 0 -> if (days == -1L) "1 day overdue" else "${-days} days overdue"
        days == 0L -> "Today"
        days == 1L -> "Tomorrow"
        else -> "In $days days"
    }
}
