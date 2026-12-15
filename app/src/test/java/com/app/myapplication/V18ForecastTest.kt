package com.app.myapplication

import com.app.myapplication.data.RenewalItem
import com.app.myapplication.domain.BudgetGuardrail
import com.app.myapplication.domain.Recurrence
import com.app.myapplication.domain.RenewalCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class V18ForecastTest {

    private val today: LocalDate = LocalDate.of(2026, 7, 27)

    private fun item(name: String, cost: Long, days: Long, recurrence: Recurrence = Recurrence.MONTHLY, currency: String = "USD", active: Boolean = true) = RenewalItem(
        name = name,
        category = RenewalCategory.SUBSCRIPTION,
        costMinor = cost,
        currencyCode = currency,
        startEpochDay = today.minusMonths(2).toEpochDay(),
        nextRenewalEpochDay = today.plusDays(days).toEpochDay(),
        recurrence = recurrence,
        isActive = active
    )

    @Test fun forecastWindowsAndHighlights() {
        val items = listOf(
            item("Music", 1199, 3),
            item("Video", 1549, 10),
            item("Annual", 120000, 20, recurrence = Recurrence.YEARLY),
            item("Euro", 5000, 5, currency = "EUR"),
            item("Paused", 9999, 1, active = false)
        )

        val f30 = BudgetGuardrail.forecast(items, days = 30, today = today)!!
        assertEquals(30, f30.days)
        assertEquals("USD", f30.currencyCode)
        assertEquals("Music", f30.firstName)
        assertEquals(today.plusDays(3), f30.firstDate)
        assertEquals("Annual", f30.largestName)
        assertEquals(120000L, f30.largestMinor)
        assertEquals(today.plusDays(20), f30.largestDate)
        assertNotNull(f30.heaviestMonthStart)
        assertTrue(f30.heaviestMonthMinor >= 120000L)
        assertTrue(f30.eventCount >= 3)

        val f365 = BudgetGuardrail.forecast(items, days = 365, today = today)!!
        assertEquals(365, f365.days)
        assertTrue(f365.totalMinor > f30.totalMinor)
        assertTrue(f365.eventCount > f30.eventCount)

        val clamped = BudgetGuardrail.forecast(items, days = 9999, today = today)!!
        assertEquals(366, clamped.days)
    }

    @Test fun forecastEmptyWindow() {
        val items = listOf(item("Annual", 120000, 200, recurrence = Recurrence.YEARLY))
        val f30 = BudgetGuardrail.forecast(items, days = 30, today = today)!!
        assertEquals(0, f30.eventCount)
        assertEquals(0L, f30.totalMinor)
        assertEquals(null, f30.firstName)
        assertEquals(null, f30.largestName)
        assertEquals(0L, f30.heaviestMonthMinor)
    }
}
