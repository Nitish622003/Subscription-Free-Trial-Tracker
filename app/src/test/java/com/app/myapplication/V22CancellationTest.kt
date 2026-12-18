package com.app.myapplication

import com.app.myapplication.data.Backup
import com.app.myapplication.data.RenewalItem
import com.app.myapplication.domain.AgendaSection
import com.app.myapplication.domain.CancellationSavings
import com.app.myapplication.domain.HomeAgenda
import com.app.myapplication.domain.HomeQuery
import com.app.myapplication.domain.HomeStatusFilter
import com.app.myapplication.domain.Recurrence
import com.app.myapplication.domain.RenewalCategory
import com.app.myapplication.domain.ShareReport
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.util.Locale

class V22CancellationTest {

    private val today: LocalDate = LocalDate.of(2026, 7, 27)

    private fun item(
        id: Long,
        name: String,
        cost: Long = 1000L,
        currency: String = "USD",
        recurrence: Recurrence = Recurrence.MONTHLY,
        category: RenewalCategory = RenewalCategory.SUBSCRIPTION,
        next: LocalDate = today.plusDays(10),
        active: Boolean = true,
        cancelledOn: LocalDate? = null,
        reason: String? = null
    ) = RenewalItem(
        id = id,
        name = name,
        category = category,
        costMinor = cost,
        currencyCode = currency,
        startEpochDay = next.minusMonths(2).toEpochDay(),
        nextRenewalEpochDay = next.toEpochDay(),
        recurrence = recurrence,
        isActive = active,
        cancelledAtEpochDay = cancelledOn?.toEpochDay(),
        cancelReason = reason
    )

    @Test fun summarizeAnnualSavingsAndReasons() {
        val items = listOf(
            item(1, "Stream", cost = 1500L, active = false, cancelledOn = today.minusDays(40), reason = CancellationSavings.REASON_TOO_EXPENSIVE),
            item(2, "Cloud", cost = 12000L, recurrence = Recurrence.YEARLY, currency = "EUR", active = false, cancelledOn = today.minusDays(5), reason = CancellationSavings.REASON_NOT_USED),
            item(3, "FreeTrial", cost = 0L, category = RenewalCategory.TRIAL, active = false, cancelledOn = today.minusDays(2), reason = CancellationSavings.REASON_TOO_EXPENSIVE),
            item(4, "Paused", cost = 9999L, active = false),
            item(5, "Active", cost = 2000L, active = true)
        )
        val summary = CancellationSavings.summarize(items, today)
        assertEquals(3, summary.cancelledCount)
        assertEquals(18000L, summary.annualizedSavedByCurrency["USD"])
        assertEquals(12000L, summary.annualizedSavedByCurrency["EUR"])
        assertEquals(2, summary.byReason[CancellationSavings.REASON_TOO_EXPENSIVE])
        assertEquals(1, summary.byReason[CancellationSavings.REASON_NOT_USED])
        assertTrue(summary.hasSavings)
    }

    @Test fun savedSinceCancellationCountsAvoidedCycles() {
        val monthly = item(
            1, "Music", cost = 1000L, recurrence = Recurrence.MONTHLY,
            next = LocalDate.of(2026, 5, 1), active = false,
            cancelledOn = LocalDate.of(2026, 5, 1)
        )
        // May 1, Jun 1, Jul 1 -> 3 charges avoided by Jul 27
        assertEquals(3000L, CancellationSavings.savedSinceCancellation(monthly, today))

        val oneTime = item(
            2, "Pass", cost = 2500L, recurrence = Recurrence.ONE_TIME,
            next = LocalDate.of(2026, 7, 10), active = false,
            cancelledOn = LocalDate.of(2026, 7, 1)
        )
        assertEquals(2500L, CancellationSavings.savedSinceCancellation(oneTime, today))

        val futureCancel = monthly.copy(cancelledAtEpochDay = today.plusDays(5).toEpochDay())
        assertEquals(0L, CancellationSavings.savedSinceCancellation(futureCancel, today))
    }

    @Test fun homeAgendaKeepsCancelledDistinctFromPaused() {
        val items = listOf(
            item(1, "Active", active = true),
            item(2, "Paused", active = false),
            item(3, "Cancelled", active = false, cancelledOn = today.minusDays(3), reason = CancellationSavings.REASON_NOT_USED)
        )
        assertEquals(listOf("Active", "Paused"), HomeAgenda.filter(items, HomeQuery(status = HomeStatusFilter.ALL)).map { it.name })
        assertEquals(listOf("Active"), HomeAgenda.filter(items, HomeQuery(status = HomeStatusFilter.ACTIVE)).map { it.name })
        assertEquals(listOf("Paused"), HomeAgenda.filter(items, HomeQuery(status = HomeStatusFilter.PAUSED)).map { it.name })
        assertEquals(listOf("Cancelled"), HomeAgenda.filter(items, HomeQuery(status = HomeStatusFilter.CANCELLED)).map { it.name })
        assertEquals(AgendaSection.CANCELLED, HomeAgenda.sectionFor(items[2], today))
    }

    @Test fun backupV5RoundTripsCancellationAndLoadsV4() {
        val cancelled = item(
            1, "OldPlan", cost = 1299L, active = false,
            cancelledOn = LocalDate.of(2026, 6, 15),
            reason = CancellationSavings.REASON_SWITCHED
        )
        val json = Backup.exportJson(listOf(cancelled))
        assertTrue(json.contains("\"version\":" + Backup.VERSION))
        val restored = Backup.importJsonDetailed(json).items.single()
        assertFalse(restored.isActive)
        assertEquals(LocalDate.of(2026, 6, 15).toEpochDay(), restored.cancelledAtEpochDay)
        assertEquals(CancellationSavings.REASON_SWITCHED, restored.cancelReason)

        // Unknown reason stripped safely; v4 without cancellation fields still loads
        val hostile = "{\"version\":4,\"items\":[{\"name\":\"Legacy\",\"category\":\"SUBSCRIPTION\",\"costMinor\":500,\"currencyCode\":\"USD\",\"startEpochDay\":20000,\"nextRenewalEpochDay\":20030,\"recurrence\":\"MONTHLY\",\"reminderLeadDays\":2,\"isActive\":true}]}"
        val legacy = Backup.importJsonDetailed(hostile).items.single()
        assertTrue(legacy.isActive)
        assertNull(legacy.cancelledAtEpochDay)
        assertNull(legacy.cancelReason)

        val unknownReason = json.replace(CancellationSavings.REASON_SWITCHED, "BAD_REASON")
        val cleaned = Backup.importJsonDetailed(unknownReason).items.single()
        assertNull(cleaned.cancelReason)
    }

    @Test fun yearRecapIncludesSavingsOnlyWhenCancelled() {
        val activeOnly = listOf(item(1, "Music", cost = 1000L, active = true))
        val withoutSavings = ShareReport.buildYearRecap(activeOnly, today, Locale.US)
        assertFalse(withoutSavings.contains("Saved by cancelling"))

        val withCancelled = activeOnly + item(
            2, "Video", cost = 1500L, active = false,
            cancelledOn = today.minusDays(10), reason = CancellationSavings.REASON_TOO_EXPENSIVE
        )
        val withSavings = ShareReport.buildYearRecap(withCancelled, today, Locale.US)
        assertTrue(withSavings.contains("Saved by cancelling (1)"))
    }
}
