package com.app.myapplication

import com.app.myapplication.data.PriceHistoryItem
import com.app.myapplication.data.RenewalItem
import com.app.myapplication.domain.ExcelExport
import com.app.myapplication.domain.Recurrence
import com.app.myapplication.domain.RenewalAnchor
import com.app.myapplication.domain.RenewalCategory
import java.io.ByteArrayInputStream
import java.time.LocalDate
import java.util.zip.ZipInputStream
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Excel (.xlsx) export: schedule math, past/predicted split, workbook validity. */
class ExcelExportTest {

    private fun item(
        id: Long,
        name: String,
        costMinor: Long,
        start: LocalDate,
        next: LocalDate,
        recurrence: Recurrence = Recurrence.MONTHLY,
        category: RenewalCategory = RenewalCategory.SUBSCRIPTION,
        active: Boolean = true,
        cancelledOn: LocalDate? = null,
        currency: String = "GBP"
    ) = RenewalItem(
        id = id,
        name = name,
        category = category,
        costMinor = costMinor,
        currencyCode = currency,
        startEpochDay = start.toEpochDay(),
        nextRenewalEpochDay = next.toEpochDay(),
        recurrence = recurrence,
        isActive = active,
        cancelledAtEpochDay = cancelledOn?.toEpochDay()
    )

    @Test fun occurrencesWalkBackToLastYearAndTagPredicted() {
        val today = LocalDate.of(2026, 12, 21)
        val monthly = item(1, "Streaming", 1000, LocalDate.of(2024, 3, 15), LocalDate.of(2027, 1, 15))
        val occ = ExcelExport.occurrences(
            listOf(monthly),
            LocalDate.of(2025, 1, 1),
            LocalDate.of(2026, 12, 31),
            today
        )
        assertEquals(24, occ.size)
        assertEquals(LocalDate.of(2025, 1, 15), occ.first().date)
        assertEquals(LocalDate.of(2026, 12, 15), occ.last().date)
        assertTrue(occ.all { !it.predicted })
    }

    @Test fun upcomingChargeIsPredictedAndPausedOrCancelledAreNot() {
        val today = LocalDate.of(2026, 12, 21)
        val active = item(1, "Active", 500, LocalDate.of(2026, 10, 25), LocalDate.of(2026, 12, 25))
        val paused = item(2, "Paused", 700, LocalDate.of(2026, 10, 26), LocalDate.of(2026, 12, 26), active = false)
        val cancelled = item(
            3, "Cancelled", 900,
            LocalDate.of(2026, 5, 10), LocalDate.of(2026, 12, 10),
            active = false, cancelledOn = LocalDate.of(2026, 6, 1)
        )
        val occ = ExcelExport.occurrences(
            listOf(active, paused, cancelled),
            LocalDate.of(2025, 1, 1),
            LocalDate.of(2026, 12, 31),
            today
        )
        val activeDates = occ.filter { it.item.id == 1L }.map { it.date to it.predicted }
        assertEquals(
            listOf(
                LocalDate.of(2026, 10, 25) to false,
                LocalDate.of(2026, 11, 25) to false,
                LocalDate.of(2026, 12, 25) to true
            ),
            activeDates
        )
        val pausedDates = occ.filter { it.item.id == 2L }.map { it.date to it.predicted }
        assertEquals(
            listOf(LocalDate.of(2026, 10, 26) to false, LocalDate.of(2026, 11, 26) to false),
            pausedDates
        )
        val cancelledDates = occ.filter { it.item.id == 3L }.map { it.date }
        assertEquals(listOf(LocalDate.of(2026, 5, 10)), cancelledDates)
    }

    @Test fun retreatKeepsMonthEndAndLeapDayAnchors() {
        val jan31 = item(1, "Monthly", 100, LocalDate.of(2026, 1, 31), LocalDate.of(2026, 2, 28))
        assertEquals(LocalDate.of(2026, 1, 31), RenewalAnchor.retreat(jan31, LocalDate.of(2026, 2, 28)))
        assertEquals(LocalDate.of(2025, 12, 31), RenewalAnchor.retreat(jan31, LocalDate.of(2026, 1, 31)))
        assertEquals(LocalDate.of(2026, 1, 31), RenewalAnchor.advance(jan31, LocalDate.of(2025, 12, 31)))

        val leap = item(2, "Yearly", 100, LocalDate.of(2024, 2, 29), LocalDate.of(2026, 2, 28), recurrence = Recurrence.YEARLY)
        assertEquals(LocalDate.of(2025, 2, 28), RenewalAnchor.retreat(leap, LocalDate.of(2026, 2, 28)))
        assertEquals(LocalDate.of(2024, 2, 29), RenewalAnchor.retreat(leap, LocalDate.of(2025, 2, 28)))
    }

    @Test fun workbookIsValidXlsxWithAllSheetsAndEscapedText() {
        val today = LocalDate.of(2026, 12, 21)
        val items = listOf(
            item(1, "Streaming & Co <Gold>", 1599, LocalDate.of(2025, 2, 10), LocalDate.of(2027, 1, 10)),
            item(
                2, "Insurance", 132000,
                LocalDate.of(2026, 1, 5), LocalDate.of(2026, 12, 30),
                recurrence = Recurrence.YEARLY, category = RenewalCategory.INSURANCE
            ),
            item(
                3, "Trial", 0,
                LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 28),
                recurrence = Recurrence.ONE_TIME, category = RenewalCategory.TRIAL
            ),
            item(
                4, "Old plan", 999,
                LocalDate.of(2025, 3, 1), LocalDate.of(2026, 3, 1),
                active = false, cancelledOn = LocalDate.of(2025, 9, 1)
            ),
            item(
                5, "Paused gym", 2500,
                LocalDate.of(2026, 1, 10), LocalDate.of(2027, 1, 10),
                active = false
            )
        )
        val history = listOf(
            PriceHistoryItem(
                id = 1, itemId = 1, costMinor = 999, currencyCode = "GBP",
                recordedAtEpochMs = 1_700_000_000_000
            )
        )
        val bytes = ExcelExport.build(items, history, today)
        val entries = unzip(bytes)

        assertTrue(entries.containsKey("[Content_Types].xml"))
        assertTrue(entries.containsKey("_rels/.rels"))
        assertTrue(entries.containsKey("xl/workbook.xml"))
        assertTrue(entries.containsKey("xl/_rels/workbook.xml.rels"))
        assertTrue(entries.containsKey("xl/styles.xml"))
        (1..4).forEach { index ->
            assertTrue("Missing sheet$index", entries.containsKey("xl/worksheets/sheet$index.xml"))
        }

        // Every XML part must be well-formed.
        val factory = DocumentBuilderFactory.newInstance().apply {
            isNamespaceAware = true
            setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
        }
        entries.forEach { (name, data) ->
            assertNotNull("Malformed $name", factory.newDocumentBuilder().parse(ByteArrayInputStream(data)).documentElement)
        }

        val workbook = String(entries.getValue("xl/workbook.xml"), Charsets.UTF_8)
        listOf("Summary", "Renewals", "Schedule", "Price history").forEach { name ->
            assertTrue("Missing sheet $name", workbook.contains("name=\"$name\""))
        }

        val summary = String(entries.getValue("xl/worksheets/sheet1.xml"), Charsets.UTF_8)
        assertTrue(summary.contains("Spend by currency"))
        assertTrue(summary.contains("This year total"))
        assertTrue(summary.contains("GBP"))

        val renewals = String(entries.getValue("xl/worksheets/sheet2.xml"), Charsets.UTF_8)
        assertTrue(renewals.contains("Cancelled"))
        assertTrue(renewals.contains("Paused"))

        val schedule = String(entries.getValue("xl/worksheets/sheet3.xml"), Charsets.UTF_8)
        assertTrue(schedule.contains("Streaming &amp; Co &lt;Gold&gt;"))
        assertTrue(schedule.contains(">Predicted<"))
        assertTrue(schedule.contains(">Past<"))
        assertTrue(schedule.contains("Insurance"))
        assertTrue(schedule.contains("<v>1320.00</v>"))
        assertTrue(schedule.contains("<v>15.99</v>"))

        val price = String(entries.getValue("xl/worksheets/sheet4.xml"), Charsets.UTF_8)
        assertTrue(price.contains("Streaming &amp; Co &lt;Gold&gt;"))
        assertTrue(price.contains("<v>9.99</v>"))
    }

    @Test fun emptyDatasetStillProducesReadableWorkbook() {
        val bytes = ExcelExport.build(emptyList(), emptyList(), LocalDate.of(2026, 12, 21))
        val entries = unzip(bytes)
        assertTrue(entries.getValue("xl/worksheets/sheet2.xml").decodeToString().contains("No items yet."))
        assertTrue(entries.getValue("xl/worksheets/sheet3.xml").decodeToString().contains("No charges scheduled"))
    }

    private fun unzip(bytes: ByteArray): Map<String, ByteArray> {
        val result = LinkedHashMap<String, ByteArray>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                result[entry.name] = zip.readBytes()
                zip.closeEntry()
            }
        }
        return result
    }
}
