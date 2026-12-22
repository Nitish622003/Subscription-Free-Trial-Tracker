package com.app.myapplication

import com.app.myapplication.data.Backup
import com.app.myapplication.data.BackupSettings
import com.app.myapplication.data.CustomTemplate
import com.app.myapplication.data.FormDraft
import com.app.myapplication.data.FormDraftCodec
import com.app.myapplication.data.PaymentRecord
import com.app.myapplication.data.RenewalItem
import com.app.myapplication.domain.Recurrence
import com.app.myapplication.domain.ReminderPlan
import com.app.myapplication.domain.RenewalCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale

class FeatureBatchV24Test {

    @Test fun reminderLeadEncodingKeepsPrimaryAndExtrasSorted() {
        val (primary, extras) = ReminderPlan.encodeLeads(listOf(7, 1, 3, 3), preferredPrimary = 3)
        assertEquals(3, primary)
        assertEquals("1,7", extras)
        assertEquals(listOf(1, 3, 7), ReminderPlan.allLeadDays(3, extras))
        // An empty selection falls back to a single on-the-day reminder.
        assertEquals(0 to "", ReminderPlan.encodeLeads(emptyList()))
    }

    @Test fun reminderPlanParsesCsvAndRejectsOutOfRange() {
        assertEquals(emptyList<Int>(), ReminderPlan.parseExtraCsv(null))
        assertEquals(emptyList<Int>(), ReminderPlan.parseExtraCsv("  "))
        assertEquals(listOf(0, 5, 30), ReminderPlan.parseExtraCsv(" 5, x, 99, 5, 0, 30, -1 "))
    }

    @Test fun reminderPlanKeepsFutureSlotsAndSingleImmediateSlot() {
        val zone = ZoneId.of("UTC")
        val now = Instant.parse("2026-01-08T12:00:00Z")
        val slots = ReminderPlan.plan(
            nextRenewal = LocalDate.of(2026, 1, 10),
            leadDays = listOf(7, 3, 1, 0),
            timeMinutes = 9 * 60,
            zone = zone,
            now = now,
            primaryLeadDays = 7
        )
        val immediates = slots.filter { it.immediate }
        assertEquals(1, immediates.size)
        assertEquals(7, immediates.first().leadDays)
        val futures = slots.filter { !it.immediate }
        assertEquals(listOf(1, 0), futures.map { it.leadDays })
        assertEquals(Instant.parse("2026-01-09T09:00:00Z"), futures[0].triggerAt)
        assertEquals(Instant.parse("2026-01-10T09:00:00Z"), futures[1].triggerAt)
    }

    @Test fun reminderPlanCollapsesLeadsClampedOntoTheSameFutureDay() {
        val zone = ZoneId.of("UTC")
        val now = Instant.parse("2026-01-08T08:00:00Z")
        val slots = ReminderPlan.plan(
            nextRenewal = LocalDate.of(2026, 1, 9),
            leadDays = listOf(1, 2, 3),
            timeMinutes = 9 * 60,
            zone = zone,
            now = now,
            primaryLeadDays = 2
        )
        // All three leads clamp to today (9:00 still in the future); a single slot is kept.
        assertEquals(1, slots.size)
        assertFalse(slots[0].immediate)
        assertEquals(2, slots[0].leadDays)
        assertEquals(Instant.parse("2026-01-08T09:00:00Z"), slots[0].triggerAt)
    }

    @Test fun reminderPlanRespectsCustomTimeOfDay() {
        val zone = ZoneId.of("UTC")
        val now = Instant.parse("2026-01-01T00:00:00Z")
        val slots = ReminderPlan.plan(
            nextRenewal = LocalDate.of(2026, 1, 10),
            leadDays = listOf(2),
            timeMinutes = 20 * 60 + 15,
            zone = zone,
            now = now
        )
        assertEquals(1, slots.size)
        assertFalse(slots[0].immediate)
        assertEquals(Instant.parse("2026-01-08T20:15:00Z"), slots[0].triggerAt)
    }

    @Test fun reminderTimeFormattingIsLocaleAware() {
        assertEquals("21:05", ReminderPlan.formatTime(21 * 60 + 5, is24Hour = true, locale = Locale.US))
        assertEquals("9:05\u202FPM", ReminderPlan.formatTime(21 * 60 + 5, is24Hour = false, locale = Locale.US).replace(" ", "\u202F"))
        assertEquals(1439, ReminderPlan.sanitizeTimeMinutes(5000))
        assertEquals(0, ReminderPlan.sanitizeTimeMinutes(-10))
    }

    @Test fun backupV8RoundTripPreservesPaymentsTemplatesAndReminders() {
        val item = RenewalItem(
            name = "Netflix",
            category = RenewalCategory.SUBSCRIPTION,
            costMinor = 1599,
            currencyCode = "GBP",
            startEpochDay = LocalDate.of(2026, 1, 1).toEpochDay(),
            nextRenewalEpochDay = LocalDate.of(2026, 2, 1).toEpochDay(),
            recurrence = Recurrence.MONTHLY,
            reminderLeadDays = 3,
            reminderTimeMinutes = 20 * 60 + 30,
            extraReminderLeadDays = "0,7",
            clientId = "client-1"
        )
        val payment = PaymentRecord(
            itemId = 42,
            itemClientId = "client-1",
            itemName = "Netflix",
            amountMinor = 1599,
            currencyCode = "GBP",
            paidAtEpochMs = 1_767_225_600_000L,
            dueEpochDay = LocalDate.of(2026, 1, 1).toEpochDay()
        )
        val template = CustomTemplate(
            name = "My gym",
            category = RenewalCategory.SUBSCRIPTION,
            recurrence = Recurrence.MONTHLY,
            costMinor = 2999,
            currencyCode = "GBP",
            reminderLeadDays = 5,
            customDays = null,
            notes = "bring towel",
            reminderTimeMinutes = 7 * 60 + 45,
            createdAtEpochMs = 1_767_000_000_000L
        )
        val settings = BackupSettings(
            currencyCode = "GBP",
            defaultLeadDays = 3,
            themeMode = "dark",
            appThemeKey = "ocean",
            monthlyBudgetMinor = 5000,
            accentKey = "default",
            surfaceEffectKey = "glass"
        )
        val json = Backup.exportJson(listOf(item), settings, listOf(payment), listOf(template))
        assertTrue(json.contains("\"version\":8"))
        assertTrue(json.contains("\"reminderTimeMinutes\":1230"))
        assertTrue(json.contains("\"extraReminderLeadDays\":\"0,7\""))

        val parsed = Backup.importJsonDetailed(json)
        assertEquals(8, parsed.version)
        assertEquals(1, parsed.items.size)
        val back = parsed.items[0]
        assertEquals(1230, back.reminderTimeMinutes)
        assertEquals("0,7", back.extraReminderLeadDays)
        assertEquals(listOf(0, 3, 7), back.reminderLeads)
        assertEquals(1, parsed.payments.size)
        assertEquals("client-1", parsed.payments[0].itemClientId)
        assertEquals(1599L, parsed.payments[0].amountMinor)
        assertEquals(1_767_225_600_000L, parsed.payments[0].paidAtEpochMs)
        assertEquals(1, parsed.templates.size)
        val backTemplate = parsed.templates[0]
        assertEquals("My gym", backTemplate.name)
        assertEquals(Recurrence.MONTHLY, backTemplate.recurrence)
        assertEquals(7 * 60 + 45, backTemplate.reminderTimeMinutes)
        assertEquals("bring towel", backTemplate.notes)
        assertNotNull(parsed.settings)
        assertEquals("GBP", parsed.settings?.currencyCode)
    }

    @Test fun legacyBackupWithoutNewFieldsKeepsDefaults() {
        val v7 = """{"version":7,"items":[{"name":"Old item","category":"SUBSCRIPTION","costMinor":500,
            "currencyCode":"USD","startEpochDay":20000,"nextRenewalEpochDay":20100,
            "recurrence":"MONTHLY","reminderLeadDays":2,"isActive":true,"clientId":"legacy-1"}],
            "settings":{"currencyCode":"EUR","defaultLeadDays":2,"themeMode":"system","appThemeKey":"sage",
            "accentKey":"default","surfaceEffectKey":"glass","monthlyBudgetMinor":0}}"""
        val parsed = Backup.importJsonDetailed(v7)
        assertEquals(7, parsed.version)
        assertEquals(1, parsed.items.size)
        assertEquals(ReminderPlan.DEFAULT_TIME_MINUTES, parsed.items[0].reminderTimeMinutes)
        assertEquals("", parsed.items[0].extraReminderLeadDays)
        assertEquals(listOf(2), parsed.items[0].reminderLeads)
        assertTrue(parsed.payments.isEmpty())
        assertTrue(parsed.templates.isEmpty())
        assertEquals("EUR", parsed.settings?.currencyCode)
    }

    @Test fun hostilePaymentsAndTemplatesAreSkipped() {
        val json = """{"version":8,"items":[{"name":"Valid","category":"SUBSCRIPTION","costMinor":100,
            "currencyCode":"USD","startEpochDay":20000,"nextRenewalEpochDay":20100,
            "recurrence":"MONTHLY","reminderLeadDays":2,"isActive":true}],
            "payments":[{"itemName":"","amountMinor":100,"currencyCode":"USD","paidAtEpochMs":1000,"dueEpochDay":20000},
            {"itemName":"Bad amount","amountMinor":-5,"currencyCode":"USD","paidAtEpochMs":1000,"dueEpochDay":20000},
            {"itemName":"Bad date","amountMinor":5,"currencyCode":"USD","paidAtEpochMs":0,"dueEpochDay":20000},
            {"itemName":"Good","amountMinor":5,"currencyCode":"USD","paidAtEpochMs":1000,"dueEpochDay":20000},
            {"itemName":"Good","amountMinor":5,"currencyCode":"USD","paidAtEpochMs":1000,"dueEpochDay":20000}],
            "templates":[{"name":"","category":"OTHER","recurrence":"ONE_TIME"},
            {"name":"Valid tpl","category":"OTHER","recurrence":"ONE_TIME","costMinor":0,"currencyCode":"USD"}]}"""
        val parsed = Backup.importJsonDetailed(json)
        assertEquals(1, parsed.items.size)
        assertEquals(1, parsed.payments.size)
        assertEquals("Good", parsed.payments[0].itemName)
        assertEquals(1, parsed.templates.size)
        assertEquals("Valid tpl", parsed.templates[0].name)
    }

    @Test fun formDraftDecodesLegacyJsonWithoutReminderFields() {
        val legacy = """{"itemId":1,"name":"Draft","categoryKey":"SUBSCRIPTION","recurrenceKey":"MONTHLY",
            "costText":"9.99","currency":"USD","lead":2,"savedAtEpochMs":5}"""
        val draft = FormDraftCodec.decode(legacy)
        assertNotNull(draft)
        assertNull(draft?.reminderTimeMinutes)
        assertNull(draft?.extraLeadsCsv)
        assertEquals("Draft", draft?.name)
        val encoded = FormDraftCodec.encode(FormDraft(name = "New", reminderTimeMinutes = 5000, extraLeadsCsv = "9, x, 1"))
        val back = FormDraftCodec.decode(encoded)
        assertEquals(1439, back?.reminderTimeMinutes)
        assertEquals("1,9", back?.extraLeadsCsv)
    }
}
