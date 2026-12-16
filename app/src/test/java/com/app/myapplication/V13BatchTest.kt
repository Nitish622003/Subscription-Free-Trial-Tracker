package com.app.myapplication

import com.app.myapplication.data.Backup
import com.app.myapplication.data.RenewalItem
import com.app.myapplication.domain.AnnualReport
import com.app.myapplication.domain.Recurrence
import com.app.myapplication.domain.RenewalCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class V13BatchTest {

    private fun item(name: String, cost: Long, rec: Recurrence, cat: RenewalCategory, cur: String = "USD") = RenewalItem(
        name = name, category = cat, costMinor = cost, currencyCode = cur,
        startEpochDay = LocalDate.of(2026, 1, 1).toEpochDay(),
        nextRenewalEpochDay = LocalDate.of(2026, 8, 1).toEpochDay(),
        recurrence = rec, isActive = true
    )

    @Test fun annualReportAggregates() {
        val items = listOf(
            item("Music", 1199, Recurrence.MONTHLY, RenewalCategory.SUBSCRIPTION),
            item("Video", 1549, Recurrence.MONTHLY, RenewalCategory.SUBSCRIPTION),
            item("GymIns", 120000, Recurrence.YEARLY, RenewalCategory.INSURANCE),
            item("Paused", 9999, Recurrence.MONTHLY, RenewalCategory.SUBSCRIPTION).copy(isActive = false),
            item("EuroThing", 1000, Recurrence.MONTHLY, RenewalCategory.SUBSCRIPTION, "EUR")
        )
        assertEquals("USD", AnnualReport.primaryCurrency(items, LocalDate.of(2026, 7, 26)))
        val r = AnnualReport.build(items, "USD")
        assertEquals(3, r.activeCount)
        // yearly: music 1199*12 + video 1549*12 + ins 120000
        assertEquals(1199L * 12 + 1549L * 12 + 120000L, r.yearlyTotalMinor)
        assertEquals(1199L + 1549L + 10000L, r.monthlyTotalMinor)
        assertEquals("GymIns", r.topItemName)
        assertEquals(2, r.slices.size)
        assertEquals(RenewalCategory.INSURANCE, r.slices.first().category)
    }

    @Test fun backupV3DedupeAndReport() {
        val dup = "{\"version\":3,\"items\":[" +
            "{\"name\":\"Same\",\"category\":\"OTHER\",\"costMinor\":100,\"currencyCode\":\"USD\",\"startEpochDay\":20000,\"nextRenewalEpochDay\":20030,\"recurrence\":\"MONTHLY\",\"reminderLeadDays\":2,\"isActive\":true}," +
            "{\"name\":\"Same\",\"category\":\"OTHER\",\"costMinor\":100,\"currencyCode\":\"USD\",\"startEpochDay\":20000,\"nextRenewalEpochDay\":20030,\"recurrence\":\"MONTHLY\",\"reminderLeadDays\":2,\"isActive\":true}," +
            "{\"name\":\"" + "x".repeat(150) + "\",\"category\":\"OTHER\",\"costMinor\":100,\"currencyCode\":\"USD\",\"startEpochDay\":20000,\"nextRenewalEpochDay\":20030,\"recurrence\":\"MONTHLY\",\"reminderLeadDays\":2,\"isActive\":true}" +
            "]}"
        val result = Backup.importJsonDetailed(dup)
        assertEquals(1, result.items.size)
        assertTrue(result.skipped >= 2)
        // export stamps exportedAt + current backup version (v4 adds optional settings)
        val json = Backup.exportJson(result.items)
        assertTrue(json.contains("\"version\":" + Backup.VERSION))
        assertTrue(json.contains("exportedAtEpochMs"))
        // legacy importJson still works
        assertEquals(1, Backup.importJson(dup).size)
    }
}
