package com.app.myapplication

import com.app.myapplication.auth.GoogleSignIn
import com.app.myapplication.data.Backup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class V13NextBatchTest {

    @Test fun backupV3DedupeReport() {
        val dup = "{\"version\":3,\"items\":[" +
            "{\"name\":\"Same\",\"category\":\"OTHER\",\"costMinor\":100,\"currencyCode\":\"USD\",\"startEpochDay\":20000,\"nextRenewalEpochDay\":20030,\"recurrence\":\"MONTHLY\",\"reminderLeadDays\":2,\"isActive\":true}," +
            "{\"name\":\"Same\",\"category\":\"OTHER\",\"costMinor\":100,\"currencyCode\":\"USD\",\"startEpochDay\":20000,\"nextRenewalEpochDay\":20030,\"recurrence\":\"MONTHLY\",\"reminderLeadDays\":2,\"isActive\":true}," +
            "{\"name\":\"" + "x".repeat(150) + "\",\"category\":\"OTHER\",\"costMinor\":100,\"currencyCode\":\"USD\",\"startEpochDay\":20000,\"nextRenewalEpochDay\":20030,\"recurrence\":\"MONTHLY\",\"reminderLeadDays\":2,\"isActive\":true}" +
            "]}"
        val result = Backup.importJsonDetailed(dup)
        assertEquals(1, result.items.size)
        assertTrue(result.skipped >= 2)
        val json = Backup.exportJson(result.items)
        assertTrue(json.contains("\"version\":" + Backup.VERSION))
        assertTrue(json.contains("exportedAtEpochMs"))
        assertEquals(1, Backup.importJson(dup).size)
    }

    @Test fun googleJwtShape() {
        assertTrue(GoogleSignIn.looksLikeJwt("eyJhbGciOiJSUzI1NiJ9.eyJzdWIiOiIxIn0.signature-part_1"))
        assertTrue(GoogleSignIn.looksLikeJwt("a.b.c"))
        assertFalse(GoogleSignIn.looksLikeJwt("not-a-jwt"))
        assertFalse(GoogleSignIn.looksLikeJwt("a.b"))
        assertFalse(GoogleSignIn.looksLikeJwt(""))
    }
}
