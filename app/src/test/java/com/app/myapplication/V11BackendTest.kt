package com.app.myapplication

import com.app.myapplication.data.Backup
import com.app.myapplication.data.PriceHistoryItem
import com.app.myapplication.data.RenewalItem
import com.app.myapplication.domain.OcrParser
import com.app.myapplication.domain.PriceChange
import com.app.myapplication.domain.Recurrence
import com.app.myapplication.domain.RenewalCategory
import com.app.myapplication.domain.Validation
import com.app.myapplication.sync.SyncMerge
import com.app.myapplication.sync.SyncRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class V11BackendTest {

    @Test fun validationRules() {
        assertNull(Validation.validateName("  Spotify  "))
        assertNotNull(Validation.validateName("   "))
        assertNotNull(Validation.validateName("x".repeat(61)))
        assertNull(Validation.validateNotes("ok"))
        assertNotNull(Validation.validateNotes("x".repeat(501)))
        assertNull(Validation.validateCostMinor(0L))
        assertNull(Validation.validateCostMinor(Validation.MAX_COST_MINOR))
        assertNotNull(Validation.validateCostMinor(-1L))
        assertNotNull(Validation.validateCostMinor(Validation.MAX_COST_MINOR + 1))
        assertNull(Validation.validateEmail("User@Example.com"))
        assertNotNull(Validation.validateEmail("not-an-email"))
        assertNotNull(Validation.validateEmail("a@b"))
        assertNull(Validation.validatePassword("longenough1"))
        assertNotNull(Validation.validatePassword("short"))
        assertEquals("user@example.com", Validation.cleanEmail(" User@Example.COM "))
        assertNull(Validation.validateCurrencyCode("usd"))
        assertNotNull(Validation.validateCurrencyCode("US"))
        assertEquals("12.99", com.app.myapplication.domain.MoneyUtils.minorToText(1299L))
    }

    @Test fun priceChangeSummary() {
        val history = listOf(
            PriceHistoryItem(itemId = 7, costMinor = 999, currencyCode = "USD", recordedAtEpochMs = 1_000L),
            PriceHistoryItem(itemId = 7, costMinor = 1199, currencyCode = "USD", recordedAtEpochMs = 2_000L),
            PriceHistoryItem(itemId = 8, costMinor = 500, currencyCode = "USD", recordedAtEpochMs = 3_000L)
        )
        val summary = PriceChange.summarize(7, history)
        assertEquals(1199L, summary.currentMinor)
        assertEquals(999L, summary.previousMinor)
        assertEquals(200L, summary.changeMinor)
        assertTrue(summary.hasIncreased)
    }

    @Test fun ocrParserExtractsFields() {
        val result = OcrParser.parse(listOf("Netflix Subscription", "Total $15.49", "Renews 2026-08-26", "Thanks"))
        assertEquals("Netflix Subscription", result.name)
        assertEquals(1549L, result.costMinor)
        assertEquals("USD", result.currencyCode)
        assertEquals(LocalDate.of(2026, 8, 26).toEpochDay(), result.dateEpochDay)
        val empty = OcrParser.parse(emptyList())
        assertNull(empty.name)
        assertNull(empty.costMinor)
    }

    @Test fun backupV2RoundTripAndV1Compat() {
        val item = RenewalItem(
            name = "Spotify", category = RenewalCategory.SUBSCRIPTION, costMinor = 1199, currencyCode = "USD",
            startEpochDay = LocalDate.of(2026, 1, 1).toEpochDay(), nextRenewalEpochDay = LocalDate.of(2026, 8, 1).toEpochDay(),
            recurrence = Recurrence.MONTHLY, clientId = "abc-123", updatedAtEpochMs = 42L
        )
        val json = Backup.exportJson(listOf(item))
        assertTrue(json.contains("\"version\":" + Backup.VERSION))
        val back = Backup.importJson(json)
        assertEquals("abc-123", back[0].clientId)
        assertEquals(42L, back[0].updatedAtEpochMs)
        // v1 payload (no sync fields) still imports with defaults.
        val v1 = "{\"version\":1,\"items\":[{\"name\":\"Old\",\"category\":\"OTHER\",\"costMinor\":100,\"currencyCode\":\"USD\",\"startEpochDay\":1,\"nextRenewalEpochDay\":2,\"recurrence\":\"ONE_TIME\",\"reminderLeadDays\":2,\"isActive\":true}]}"
        val old = Backup.importJson(v1)
        assertEquals("", old[0].clientId)
        assertEquals(0L, old[0].updatedAtEpochMs)
    }

    @Test fun syncMergeLastWriteWins() {
        val older = SyncRecord(clientId = "x", updatedAtEpochMs = 100L)
        val newer = SyncRecord(clientId = "x", updatedAtEpochMs = 200L, deleted = true)
        val other = SyncRecord(clientId = "y", updatedAtEpochMs = 50L, item = com.app.myapplication.sync.RenewalItemRecord(name = "Y", category = "OTHER", costMinor = 1, currencyCode = "USD", startEpochDay = 1, nextRenewalEpochDay = 2, recurrence = "ONE_TIME"))
        val merged = SyncMerge.merge(listOf(older, other), listOf(newer))
        assertEquals(2, merged.size)
        assertTrue(merged.first { it.clientId == "x" }.deleted)
        assertEquals(1, SyncMerge.liveRecords(merged).size)
    }

    internal val endMarker = true
}
