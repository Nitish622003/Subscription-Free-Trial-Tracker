package com.app.myapplication

import com.app.myapplication.data.RenewalItem
import com.app.myapplication.domain.Recurrence
import com.app.myapplication.domain.RenewalCategory
import com.app.myapplication.domain.ShareReport
import com.app.myapplication.security.PinHasher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.util.Locale

class V12BatchTest {

    private fun item(name: String, cost: Long, rec: Recurrence, days: Long, cur: String = "USD") = RenewalItem(
        name = name, category = RenewalCategory.SUBSCRIPTION, costMinor = cost, currencyCode = cur,
        startEpochDay = LocalDate.of(2026, 1, 1).toEpochDay(),
        nextRenewalEpochDay = LocalDate.of(2026, 7, 26).plusDays(days).toEpochDay(),
        recurrence = rec, isActive = true
    )

    @Test fun shareReportSummarizes() {
        val today = LocalDate.of(2026, 7, 26)
        val text = ShareReport.build(
            listOf(
                item("Music", 1199, Recurrence.MONTHLY, 3),
                item("Video", 1549, Recurrence.MONTHLY, 10),
                item("PausedOne", 500, Recurrence.MONTHLY, 1).copy(isActive = false)
            ),
            today, Locale.US
        )
        assertTrue(text.contains("Music"))
        assertTrue(text.contains("Video"))
        assertFalse(text.contains("PausedOne"))
        assertTrue(text.contains("Coming up"))
        // Empty state
        val empty = ShareReport.build(emptyList(), today, Locale.US)
        assertTrue(empty.contains("No active subscriptions"))
    }

    @Test fun pinHasherRoundTrip() {
        val stored = PinHasher.hashPin("1234")
        assertTrue(stored.startsWith("pbkdf2\$"))
        assertFalse(stored.contains("1234"))
        assertTrue(PinHasher.verify("1234", stored))
        assertFalse(PinHasher.verify("4321", stored))
        assertTrue(PinHasher.isValidPinFormat("1234"))
        assertFalse(PinHasher.isValidPinFormat("12"))
        assertFalse(PinHasher.isValidPinFormat("12a4"))
        // Distinct salts -> distinct hashes for same PIN
        assertFalse(PinHasher.hashPin("1234") == PinHasher.hashPin("1234"))
        assertEquals(5, PinHasher.hashPin("9999").split("\$").size)
    }
}
