package com.app.myapplication

import com.app.myapplication.data.FormDraft
import com.app.myapplication.data.FormDraftCodec
import com.app.myapplication.data.FormDraftCodec.sanitized
import com.app.myapplication.domain.OcrParser
import com.app.myapplication.domain.Validation
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Draft persistence + receipt OCR heuristics. */
class FormDraftOcrTest {

    @Test fun formDraftRoundTrips() {
        val draft = FormDraft(
            itemId = 42L,
            name = "Spotify",
            categoryKey = "SUBSCRIPTION",
            recurrenceKey = "MONTHLY",
            costText = "11.99",
            currency = "USD",
            pickedEpochDay = LocalDate.of(2026, 8, 26).toEpochDay(),
            lead = 3,
            customDaysText = "30",
            notes = "family plan",
            templateKey = "spotify",
            isFree = false,
            savedAtEpochMs = 123L
        )
        assertEquals(draft, FormDraftCodec.decode(FormDraftCodec.encode(draft)))
    }

    @Test fun formDraftRejectsGarbageAndIgnoresUnknownKeys() {
        assertNull(FormDraftCodec.decode(null))
        assertNull(FormDraftCodec.decode(""))
        assertNull(FormDraftCodec.decode("{not json"))
        val decoded = FormDraftCodec.decode("""{"itemId":7,"name":"Hi","futureField":true}""")
        assertEquals(7L, decoded?.itemId)
        assertEquals("Hi", decoded?.name)
    }

    @Test fun formDraftSanitizesHostileValues() {
        val dirty = FormDraft(
            itemId = -5L,
            name = "x".repeat(200),
            categoryKey = "NOT_A_CATEGORY",
            recurrenceKey = "NOT_A_RECURRENCE",
            costText = "1a2b.3",
            currency = "usd",
            pickedEpochDay = 999_999_999_999L,
            lead = 99,
            customDaysText = "3x0",
            notes = "n".repeat(900),
            savedAtEpochMs = -1L
        ).sanitized()
        assertEquals(0L, dirty.itemId)
        assertEquals(Validation.MAX_NAME_LEN, dirty.name.length)
        assertEquals("", dirty.categoryKey)
        assertEquals("", dirty.recurrenceKey)
        assertEquals("12.3", dirty.costText)
        assertEquals("USD", dirty.currency)
        assertNull(dirty.pickedEpochDay)
        assertEquals(Validation.MAX_REMINDER_LEAD_DAYS, dirty.lead)
        assertEquals("30", dirty.customDaysText)
        assertEquals(Validation.MAX_NOTES_LEN, dirty.notes.length)
        assertEquals(0L, dirty.savedAtEpochMs)
    }

    @Test fun receiptPrefersGrandTotalOverTaxAndSubtotal() {
        val result = OcrParser.parse(
            listOf("Corner Cafe", "Latte 4.50", "Subtotal 4.50", "Tax 0.36", "TOTAL 4.86", "VISA ****1234")
        )
        assertEquals(486L, result.costMinor)
        assertEquals("Corner Cafe", result.name)
    }

    @Test fun receiptSkipsDatesCardNumbersAndYearsAsAmounts() {
        assertEquals(1999L, OcrParser.parse(listOf("Total 12/08/2026", "Amount 19.99")).costMinor)
        assertEquals(999L, OcrParser.parse(listOf("Card 4111 1111 1111 1111", "Paid 9.99")).costMinor)
        assertNull(OcrParser.parse(listOf("Order 2026", "Thanks")).costMinor)
    }

    @Test fun receiptHandlesCurrencySymbolsAndThousands() {
        val euro = OcrParser.parse(listOf("Spotify Premium", "Total 10,99 \u20AC"))
        assertEquals(1099L, euro.costMinor)
        assertEquals("EUR", euro.currencyCode)

        val rupee = OcrParser.parse(listOf("Netflix", "Total \u20B9649.00"))
        assertEquals(64900L, rupee.costMinor)
        assertEquals("INR", rupee.currencyCode)

        assertEquals(129900L, OcrParser.parse(listOf("Adobe", "Total 1,299.00")).costMinor)
        assertEquals(129900L, OcrParser.parse(listOf("Adobe", "Total 1299,00")).costMinor)
        assertEquals("USD", OcrParser.parse(listOf("Total USD 15.49")).currencyCode)
    }

    @Test fun receiptPrefersTotalWhenSeveralAmountsShareALine() {
        assertEquals(1320L, OcrParser.parse(listOf("Subtotal 12.00 Tax 1.20 Total 13.20")).costMinor)
    }

    @Test fun receiptNameSkipsReceiptNoise() {
        val result = OcrParser.parse(listOf("RECEIPT", "Netflix Subscription", "Total $15.49"))
        assertEquals("Netflix Subscription", result.name)
    }

    @Test fun receiptDatesSupportSlashAndMonthNames() {
        val expected = LocalDate.of(2026, 8, 26).toEpochDay()
        assertEquals(expected, OcrParser.parse(listOf("Renews 26/08/2026")).dateEpochDay)
        assertEquals(expected, OcrParser.parse(listOf("Next payment Aug 26, 2026")).dateEpochDay)
        assertEquals(expected, OcrParser.parse(listOf("Renews 2026-08-26")).dateEpochDay)
    }

    @Test fun receiptRejectsImplausibleTotals() {
        assertNull(OcrParser.parse(listOf("Total 99,999,999.99")).costMinor)
        assertTrue(OcrParser.parse(emptyList()).costMinor == null)
    }
}
