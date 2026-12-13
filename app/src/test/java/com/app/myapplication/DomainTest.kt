package com.app.myapplication

import com.app.myapplication.data.RenewalItem
import com.app.myapplication.domain.DateUtils
import com.app.myapplication.domain.MoneyUtils
import com.app.myapplication.domain.Recurrence
import com.app.myapplication.domain.RenewalCategory
import com.app.myapplication.domain.SpendCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class DomainTest {
    private fun item(cost: Long, rec: Recurrence, date: LocalDate, cur: String = "USD", active: Boolean = true, cat: RenewalCategory = RenewalCategory.SUBSCRIPTION) =
        RenewalItem(name = "X", category = cat, costMinor = cost, currencyCode = cur, startEpochDay = date.minusDays(30).toEpochDay(), nextRenewalEpochDay = date.toEpochDay(), recurrence = rec, isActive = active)

    @Test fun monthlyTotals() {
        val today = LocalDate.of(2026, 7, 26)
        val items = listOf(
            item(1200, Recurrence.MONTHLY, today.plusDays(5)),
            item(12000, Recurrence.YEARLY, today.plusDays(20)),
            item(600, Recurrence.WEEKLY, today.plusDays(40)),
            item(9999, Recurrence.MONTHLY, today.plusDays(2), cur = "INR")
        )
        val totals = SpendCalculator.totals(items, today)
        val usd = totals.first { it.currencyCode == "USD" }
        assertEquals(1200 + 1000 + 2600, usd.monthlyMinor)
        assertEquals(1200 * 12 + 12000 + 600 * 52, usd.yearlyMinor)
        assertEquals(1200 + 12000, usd.next30DaysMinor)
        assertEquals(9999, totals.first { it.currencyCode == "INR" }.monthlyMinor)
    }

    @Test fun advanceAndRoll() {
        assertEquals(LocalDate.of(2026, 2, 28), DateUtils.advance(LocalDate.of(2026, 1, 31), Recurrence.MONTHLY))
        assertNull(DateUtils.advance(LocalDate.of(2026, 1, 31), Recurrence.ONE_TIME))
        val rolled = DateUtils.rollForward(LocalDate.of(2026, 1, 1), Recurrence.MONTHLY, reference = LocalDate.of(2026, 3, 15))
        assertEquals(LocalDate.of(2026, 4, 1), rolled)
    }

    @Test fun moneyParse() {
        assertEquals(1299L, MoneyUtils.parseToMinor("12.99"))
        assertEquals(1200L, MoneyUtils.parseToMinor("12"))
        assertEquals(null, MoneyUtils.parseToMinor("-5"))
        assertEquals("12.99", MoneyUtils.minorToText(1299))
    }

    @Test fun reminderClamp() {
        val today = LocalDate.of(2026, 7, 26)
        assertEquals(today, DateUtils.reminderDate(today.plusDays(1), 2, today))
        assertEquals(today.plusDays(3), DateUtils.reminderDate(today.plusDays(5), 2, today))
    }
}
