package com.app.myapplication

import com.app.myapplication.data.RenewalItem
import com.app.myapplication.domain.CalendarOccurrences
import com.app.myapplication.domain.Recurrence
import com.app.myapplication.domain.RenewalCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class V19CalendarTest {

    private fun item(name: String, date: LocalDate, cost: Long = 1000L, recurrence: Recurrence = Recurrence.MONTHLY, customDays: Int? = null, active: Boolean = true, currency: String = "USD") = RenewalItem(
        name = name,
        category = RenewalCategory.SUBSCRIPTION,
        costMinor = cost,
        currencyCode = currency,
        startEpochDay = date.minusMonths(3).toEpochDay(),
        nextRenewalEpochDay = date.toEpochDay(),
        recurrence = recurrence,
        customDays = customDays,
        isActive = active
    )

    @Test fun monthlyExpandsIntoTargetMonthAndSkipsPaused() {
        val anchor = LocalDate.of(2026, 1, 15)
        val items = listOf(
            item("Monthly", anchor),
            item("Paused", anchor, active = false),
            item("Euro", anchor.withDayOfMonth(20), currency = "EUR")
        )
        val summary = CalendarOccurrences.summarize(items, YearMonth.of(2026, 3))
        assertEquals(listOf(LocalDate.of(2026, 3, 15)), summary.byDay.keys.filter { it.dayOfMonth == 15 })
        assertEquals(1000L, summary.totalMinorByCurrency["USD"])
        assertEquals(1000L, summary.totalMinorByCurrency["EUR"])
        assertTrue(summary.byDay.values.flatten().none { it.item.name == "Paused" })
    }

    @Test fun weeklyCustomAndOneTimeOccurrences() {
        val items = listOf(
            item("Weekly", LocalDate.of(2026, 7, 6), recurrence = Recurrence.WEEKLY),
            item("Custom10", LocalDate.of(2026, 7, 2), recurrence = Recurrence.CUSTOM_DAYS, customDays = 10),
            item("Once", LocalDate.of(2026, 7, 20), recurrence = Recurrence.ONE_TIME)
        )
        val occ = CalendarOccurrences.occurrencesInMonth(items, YearMonth.of(2026, 7))
        val weekly = occ.filter { it.item.name == "Weekly" }.map { it.date.dayOfMonth }
        assertEquals(listOf(6, 13, 20, 27), weekly)
        val custom = occ.filter { it.item.name == "Custom10" }.map { it.date.dayOfMonth }
        assertEquals(listOf(2, 12, 22), custom)
        assertEquals(listOf(LocalDate.of(2026, 7, 20)), occ.filter { it.item.name == "Once" }.map { it.date })
    }

    @Test fun yearlyAnchorAndEmptyMonth() {
        val items = listOf(item("Annual", LocalDate.of(2025, 8, 10), recurrence = Recurrence.YEARLY))
        val summary = CalendarOccurrences.summarize(items, YearMonth.of(2026, 8))
        assertEquals(listOf(LocalDate.of(2026, 8, 10)), summary.byDay.keys.toList())
        val empty = CalendarOccurrences.summarize(items, YearMonth.of(2026, 9))
        assertTrue(empty.byDay.isEmpty())
        assertTrue(empty.totalMinorByCurrency.isEmpty())
    }

    @Test fun monthSummaryTotalsByCurrency() {
        val items = listOf(
            item("A", LocalDate.of(2026, 7, 5), cost = 1200L),
            item("B", LocalDate.of(2026, 7, 5), cost = 800L),
            item("C", LocalDate.of(2026, 7, 9), cost = 500L, currency = "EUR")
        )
        val summary = CalendarOccurrences.summarize(items, YearMonth.of(2026, 7))
        assertEquals(2000L, summary.totalMinorByCurrency["USD"])
        assertEquals(500L, summary.totalMinorByCurrency["EUR"])
        assertEquals(2, summary.byDay.getValue(LocalDate.of(2026, 7, 5)).size)
    }
}
