package com.app.myapplication

import com.app.myapplication.data.RenewalItem
import com.app.myapplication.domain.PriceChange
import com.app.myapplication.domain.Recurrence
import com.app.myapplication.domain.RenewalCategory
import com.app.myapplication.domain.TrialGuard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class V20TrialGuardTest {

    private val today: LocalDate = LocalDate.of(2026, 7, 27)

    private fun item(
        id: Long,
        name: String,
        days: Long,
        cost: Long = 999L,
        category: RenewalCategory = RenewalCategory.TRIAL,
        currency: String = "USD",
        active: Boolean = true
    ) = RenewalItem(
        id = id,
        name = name,
        category = category,
        costMinor = cost,
        currencyCode = currency,
        startEpochDay = today.minusDays(30).toEpochDay(),
        nextRenewalEpochDay = today.plusDays(days).toEpochDay(),
        recurrence = Recurrence.MONTHLY,
        isActive = active
    )

    @Test fun trialsEndingSoonFiltersWindowAndSorts() {
        val items = listOf(
            item(1, "Later", 20),
            item(2, "Soon", 2),
            item(3, "Tomorrow", 1),
            item(4, "Paused", 1, active = false),
            item(5, "Subscription", 1, category = RenewalCategory.SUBSCRIPTION),
            item(6, "Past", -1)
        )
        val warnings = TrialGuard.trialsEndingSoon(items, withinDays = 7, today = today)
        assertEquals(listOf("Tomorrow", "Soon"), warnings.map { it.item.name })
        assertTrue(warnings.all { it.daysLeft in 0..7 })
    }

    @Test fun exposureGroupsByCurrencyAndSkipsFree() {
        val items = listOf(
            item(1, "A", 1, cost = 1000L),
            item(2, "B", 3, cost = 500L),
            item(3, "Euro", 4, cost = 2000L, currency = "EUR"),
            item(4, "Free", 2, cost = 0L)
        )
        val warnings = TrialGuard.trialsEndingSoon(items, withinDays = 7, today = today)
        val exposure = TrialGuard.exposureByCurrency(warnings)
        assertEquals(1500L, exposure["USD"])
        assertEquals(2000L, exposure["EUR"])
        assertEquals(2, exposure.size)
    }

    @Test fun priceRisesUsesFirstChangeAndFiltersDecreases() {
        val items = listOf(
            item(1, "Raised", 10, category = RenewalCategory.SUBSCRIPTION),
            item(2, "Lowered", 10, category = RenewalCategory.SUBSCRIPTION),
            item(3, "Flat", 10, category = RenewalCategory.SUBSCRIPTION),
            item(4, "PausedRaised", 10, category = RenewalCategory.SUBSCRIPTION, active = false)
        )
        val summaries = listOf(
            PriceChange.Summary(1, 1500L, 1200L, 1000L, 300L, 500L, 25.0, 50.0),
            PriceChange.Summary(2, 800L, 1000L, 1000L, -200L, -200L, -20.0, -20.0),
            PriceChange.Summary(3, 1000L, 1000L, 1000L, 0L, 0L, 0.0, 0.0),
            PriceChange.Summary(4, 2000L, 1500L, 1000L, 500L, 1000L, 33.0, 100.0)
        )
        val rises = TrialGuard.priceRises(items, summaries)
        assertEquals(listOf("Raised"), rises.map { it.name })
        assertEquals(500L, rises.first().deltaMinor)
        assertEquals(500L, TrialGuard.totalRiseByCurrency(rises)["USD"])
    }

    @Test fun emptyListsAreSafe() {
        assertTrue(TrialGuard.trialsEndingSoon(emptyList(), today = today).isEmpty())
        assertTrue(TrialGuard.exposureByCurrency(emptyList()).isEmpty())
        assertTrue(TrialGuard.priceRises(emptyList(), emptyList()).isEmpty())
        assertTrue(TrialGuard.totalRiseByCurrency(emptyList()).isEmpty())
    }
}
