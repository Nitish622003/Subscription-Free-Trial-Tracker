package com.app.myapplication

import com.app.myapplication.data.RenewalItem
import com.app.myapplication.domain.BudgetGuardrail
import com.app.myapplication.domain.BudgetStatus
import com.app.myapplication.domain.Recurrence
import com.app.myapplication.domain.RenewalCategory
import com.app.myapplication.domain.ShareReport
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.util.Locale

class V16InsightsTest {

    private val today: LocalDate = LocalDate.of(2026, 7, 27)

    private fun item(
        name: String,
        cost: Long,
        days: Long,
        recurrence: Recurrence = Recurrence.MONTHLY,
        category: RenewalCategory = RenewalCategory.SUBSCRIPTION,
        currency: String = "USD",
        active: Boolean = true
    ) = RenewalItem(
        name = name,
        category = category,
        costMinor = cost,
        currencyCode = currency,
        startEpochDay = today.minusMonths(2).toEpochDay(),
        nextRenewalEpochDay = today.plusDays(days).toEpochDay(),
        recurrence = recurrence,
        isActive = active
    )

    @Test fun budgetStatesRoundedAndForecastCountsRecurrences() {
        val items = listOf(
            item("Music", 1199, 3),
            item("Video", 1549, 10),
            item("YearlyPlan", 120000, 20, recurrence = Recurrence.YEARLY),
            item("Paused", 9999, 1, active = false),
            item("Euro", 5000, 5, currency = "EUR")
        )
        assertEquals(BudgetStatus.NO_BUDGET, BudgetGuardrail.stateFor(items, 0L, today)?.status)
        assertEquals(BudgetStatus.UNDER, BudgetGuardrail.stateFor(items, 20000L, today)?.status)
        assertEquals(BudgetStatus.NEAR_LIMIT, BudgetGuardrail.stateFor(items, 15000L, today)?.status)

        val over = BudgetGuardrail.stateFor(items, 10000L, today)!!
        assertEquals(BudgetStatus.OVER, over.status)
        assertEquals("USD", over.currencyCode)
        assertEquals(1199L + 1549L + 10000L, over.monthlyMinor)
        assertEquals(1199L + 1549L + 10000L - 10000L, over.overByMinor)
        assertTrue(over.percentUsed > 100)

        val forecast = BudgetGuardrail.forecast(items, days = 90, today = today)!!
        assertEquals("USD", forecast.currencyCode)
        assertEquals(90, forecast.days)
        // Music (monthly every ~30d) + Video + YearlyPlan within 90d.
        assertTrue(forecast.eventCount >= 7)
        assertEquals("Music", forecast.firstName)
        assertEquals(today.plusDays(3), forecast.firstDate)
        assertTrue(forecast.totalMinor > 120000L)
    }

    @Test fun recapUsesPrimaryCurrencyAndForecast() {
        val text = ShareReport.buildYearRecap(
            listOf(
                item("Music", 1199, 3),
                item("Video", 1549, 10),
                item("EuroOnly", 5000, 5, currency = "EUR")
            ),
            today,
            Locale.US
        )
        assertTrue(text.contains("My Renewals year"))
        assertTrue(text.contains("Yearly run-rate"))
        assertTrue(text.contains("Monthly run-rate"))
        assertTrue(text.contains("Due in next 90 days"))
        assertTrue(text.contains("Biggest subscription"))
        assertTrue(text.contains("By category (yearly)"))
    }
}
