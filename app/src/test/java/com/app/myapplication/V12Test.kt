package com.app.myapplication

import com.app.myapplication.data.Backup
import com.app.myapplication.domain.NotificationParser
import com.app.myapplication.domain.Validation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class V12Test {

    @Test fun notificationParserGateAndFields() {
        // Play-Store style billing text
        val p = NotificationParser.parse("Google Play", "Your Spotify subscription was charged $11.99. Renews on 2026-08-01.", "com.android.vending")
        assertNotNull(p)
        assertEquals("Spotify", p?.name)
        assertEquals(1199L, p?.costMinor)
        assertEquals("USD", p?.currencyCode)
        assertNotNull(p?.epochDay)

        // Thousands separator + EUR
        val q = NotificationParser.parse("Invoice", "Payment received: 1.234,56 EUR for your plan", "com.example.bank")
        assertNotNull(q)
        assertEquals(123456L, q?.costMinor)
        assertEquals("EUR", q?.currencyCode)

        // Random non-billing notification rejected
        assertNull(NotificationParser.parse("Message", "Hey, are we still meeting tomorrow?", "com.example.chat"))

        // Keyword present but no amount -> still a draft with null cost
        val r = NotificationParser.parse("Netflix", "Your subscription renews soon", "com.example.mail")
        assertNotNull(r)
        assertNull(r?.costMinor)
    }

    @Test fun validationEdges() {
        assertNotNull(Validation.validateEmail("a@@b.com"))
        assertNotNull(Validation.validateEmail("a@b..com"))
        assertNotNull(Validation.validateEmail("a b@c.com"))
        assertNull(Validation.validateEmail("first.last+tag@sub.example.co"))
        assertNotNull(Validation.validatePasswordConfirmation("password1", "password2"))
        assertNull(Validation.validatePasswordConfirmation("password1", "password1"))
        assertNotNull(Validation.validateCostText("1e5"))
        assertNotNull(Validation.validateCostText("99999999.99"))
        assertNull(Validation.validateCostText("12.99"))
        assertNull(Validation.validateCostText(""))
        assertNotNull(Validation.validateName("badname"))
    }

    @Test fun backupImportSkipsHostileRows() {
        val hostile = "{\"version\":2,\"items\":[" +
            "{\"name\":\"BadCost\",\"category\":\"OTHER\",\"costMinor\":-5,\"currencyCode\":\"USD\",\"startEpochDay\":20000,\"nextRenewalEpochDay\":20030,\"recurrence\":\"MONTHLY\",\"reminderLeadDays\":2,\"isActive\":true}," +
            "{\"name\":\"Good\",\"category\":\"OTHER\",\"costMinor\":500,\"currencyCode\":\"ZZZ\",\"startEpochDay\":20000,\"nextRenewalEpochDay\":20030,\"recurrence\":\"MONTHLY\",\"reminderLeadDays\":99,\"isActive\":true}" +
            "]}"
        val out = Backup.importJson(hostile)
        assertEquals(1, out.size)
        assertEquals("Good", out[0].name)
        assertEquals("USD", out[0].currencyCode) // invalid currency coerced
        assertEquals(30, out[0].reminderLeadDays) // lead clamped
    }

    @Test fun backupRejectsOversized() {
        var threw = false
        try {
            Backup.importJson("x".repeat(5_000_001))
        } catch (e: Exception) {
            threw = true
        }
        assertTrue(threw)
    }
}
