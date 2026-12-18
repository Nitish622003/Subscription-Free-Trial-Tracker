package com.app.myapplication

import com.app.myapplication.data.RenewalItem
import com.app.myapplication.domain.CalendarOccurrences
import com.app.myapplication.domain.DateUtils
import com.app.myapplication.domain.Recurrence
import com.app.myapplication.domain.RenewalAnchor
import com.app.myapplication.domain.RenewalCategory
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class V21AnchorAndCalendarTest {

    @Test fun monthlyAnchorRestoresJan31AfterFebruary() {
        val item = RenewalItem(
            id = 1,
            name = "Rent",
            category = RenewalCategory.SUBSCRIPTION,
            costMinor = 150000L,
            currencyCode = "USD",
            startEpochDay = LocalDate.of(2026, 1, 31).toEpochDay(),
            nextRenewalEpochDay = LocalDate.of(2026, 1, 31).toEpochDay(),
            recurrence = Recurrence.MONTHLY
        )
        val feb = RenewalAnchor.advance(item, LocalDate.of(2026, 1, 31))
        val mar = RenewalAnchor.advance(item, feb!!)
        val apr = RenewalAnchor.advance(item, mar!!)
        assertEquals(LocalDate.of(2026, 2, 28), feb)
        assertEquals(LocalDate.of(2026, 3, 31), mar)
        assertEquals(LocalDate.of(2026, 4, 30), apr)
    }

    @Test fun yearlyAnchorRestoresFeb29InLeapYear() {
        val item = RenewalItem(
            id = 2,
            name = "Leap Plan",
            category = RenewalCategory.SUBSCRIPTION,
            costMinor = 5000L,
            currencyCode = "USD",
            startEpochDay = LocalDate.of(2024, 2, 29).toEpochDay(),
            nextRenewalEpochDay = LocalDate.of(2024, 2, 29).toEpochDay(),
            recurrence = Recurrence.YEARLY
        )
        var d = LocalDate.of(2024, 2, 29)
        d = RenewalAnchor.advance(item, d)!! // 2025
        assertEquals(LocalDate.of(2025, 2, 28), d)
        d = RenewalAnchor.advance(item, d)!! // 2026
        assertEquals(LocalDate.of(2026, 2, 28), d)
        d = RenewalAnchor.advance(item, d)!! // 2027
        assertEquals(LocalDate.of(2027, 2, 28), d)
        d = RenewalAnchor.advance(item, d)!! // 2028 (leap year)
        assertEquals(LocalDate.of(2028, 2, 29), d)
    }

    @Test fun dateUtilsAdvanceWithoutAnchorKeepsOldBehaviour() {
        val feb = DateUtils.advance(LocalDate.of(2026, 1, 31), Recurrence.MONTHLY)
        assertEquals(LocalDate.of(2026, 2, 28), feb)
        assertEquals(LocalDate.of(2026, 3, 28), DateUtils.advance(feb!!, Recurrence.MONTHLY))
    }

    @Test fun calendarRepeatsAndAnchoredMonthlyMatch() {
        val weekly = RenewalItem(
            id = 10,
            name = "Gym",
            category = RenewalCategory.SUBSCRIPTION,
            costMinor = 1000L,
            currencyCode = "USD",
            startEpochDay = LocalDate.of(2026, 7, 1).toEpochDay(),
            nextRenewalEpochDay = LocalDate.of(2026, 7, 6).toEpochDay(),
            recurrence = Recurrence.WEEKLY
        )
        val jan31 = RenewalItem(
            id = 11,
            name = "Cloud",
            category = RenewalCategory.SUBSCRIPTION,
            costMinor = 2000L,
            currencyCode = "USD",
            startEpochDay = LocalDate.of(2026, 1, 31).toEpochDay(),
            nextRenewalEpochDay = LocalDate.of(2026, 2, 28).toEpochDay(),
            recurrence = Recurrence.MONTHLY
        )
        val julySummary = CalendarOccurrences.summarize(listOf(weekly), YearMonth.of(2026, 7))
        assertEquals(1, julySummary.repeats.size)
        assertEquals("Gym", julySummary.repeats.first().item.name)
        assertEquals(4, julySummary.repeats.first().count)
        assertEquals(4000L, julySummary.repeats.first().totalMinor)

        val marchOcc = CalendarOccurrences.occurrencesInMonth(listOf(jan31), YearMonth.of(2026, 3))
        assertEquals(listOf(LocalDate.of(2026, 3, 31)), marchOcc.map { it.date })
    }

    @Test fun editedNextRenewalDayIsNotOverriddenByStartDay() {
        val item = RenewalItem(
            id = 3,
            name = "Video",
            category = RenewalCategory.SUBSCRIPTION,
            costMinor = 1549L,
            currencyCode = "USD",
            startEpochDay = LocalDate.of(2026, 5, 27).toEpochDay(),
            nextRenewalEpochDay = LocalDate.of(2026, 8, 6).toEpochDay(),
            recurrence = Recurrence.MONTHLY
        )
        assertEquals(LocalDate.of(2026, 9, 6), RenewalAnchor.advance(item, item.nextRenewalDate))
    }
}
