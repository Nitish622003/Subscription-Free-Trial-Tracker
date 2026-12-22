package com.app.myapplication.domain

import com.app.myapplication.data.PriceHistoryItem
import com.app.myapplication.data.RenewalItem
import java.io.ByteArrayOutputStream
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Dependency-free Excel (.xlsx) report writer.
 *
 * Emits a real Office Open XML workbook (a zip of XML parts, no Apache POI) with four sheets:
 *  - Summary: spend by currency for last year / this year so far / rest of this year
 *    (predicted) / full year, plus monthly and category breakdowns for the current year.
 *  - Renewals: every tracked item with its schedule settings and status.
 *  - Schedule: every individual occurrence from Jan 1 of last year through Dec 31 of the
 *    current year, tagged as Past (already-due schedule) or Predicted (upcoming).
 *  - Price history: recorded price points per item.
 *
 * Amounts are written as real numbers (major units, 2-decimal number format) with a separate
 * Currency column so the sheets can be filtered, sorted and pivoted in Excel. Pure/JVM-safe.
 */
object ExcelExport {

    const val STYLE_NORMAL = 0
    const val STYLE_HEADER = 1
    const val STYLE_MONEY = 2
    const val STYLE_TITLE = 3
    const val STYLE_SECTION = 4

    const val MIME_TYPE = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"

    sealed interface Cell {
        val style: Int

        data class Text(val value: String, override val style: Int = STYLE_NORMAL) : Cell
        data class Number(val value: String, override val style: Int = STYLE_NORMAL) : Cell
    }

    data class Sheet(
        val name: String,
        val rows: List<List<Cell>>,
        val columnWidths: List<Double> = emptyList(),
        val freezeRows: Int = 0
    )

    /** One scheduled charge for an item. [predicted] is true for today and later. */
    data class Occurrence(val date: LocalDate, val item: RenewalItem, val predicted: Boolean) {
        val amountMinor: Long get() = item.costMinor
        val currencyCode: String get() = item.currencyCode
    }

    fun build(
        items: List<RenewalItem>,
        priceHistory: List<PriceHistoryItem> = emptyList(),
        today: LocalDate = LocalDate.now()
    ): ByteArray = writeXlsx(buildSheets(items, priceHistory, today))

    /**
     * Walks each item's recurrence backwards from its next renewal date to cover past
     * occurrences, then forwards for upcoming ones, clamped to [from]..[to] and the item's
     * start date. Cancelled items stop at their cancellation day; paused items contribute
     * history only (no predicted charges).
     */
    fun occurrences(
        items: List<RenewalItem>,
        from: LocalDate,
        to: LocalDate,
        today: LocalDate = LocalDate.now()
    ): List<Occurrence> {
        val result = mutableListOf<Occurrence>()
        items.forEach { item ->
            val start = LocalDate.ofEpochDay(item.startEpochDay)
            val next = LocalDate.ofEpochDay(item.nextRenewalEpochDay)
            val cancelled = item.cancelledAtEpochDay?.let { LocalDate.ofEpochDay(it) }
            val earliest = if (start.isAfter(from)) start else from
            val dates = sortedSetOf<LocalDate>()

            var cursor: LocalDate? = next
            var guard = 0
            while (cursor != null && !cursor.isBefore(earliest) && guard < 1200) {
                if (!cursor.isAfter(to)) dates += cursor
                cursor = RenewalAnchor.retreat(item, cursor)
                guard++
            }

            cursor = next
            guard = 0
            while (cursor != null && !cursor.isAfter(to) && guard < 1200) {
                if (!cursor.isBefore(earliest)) dates += cursor
                cursor = RenewalAnchor.advance(item, cursor)
                guard++
            }

            dates.forEach { date ->
                val isFuture = !date.isBefore(today)
                if (cancelled != null && !date.isBefore(cancelled)) return@forEach
                if (!item.isActive && cancelled == null && isFuture) return@forEach
                result += Occurrence(date, item, predicted = isFuture)
            }
        }
        return result.sortedWith(compareBy<Occurrence> { it.date }.thenBy { it.item.name.lowercase() })
    }

    private fun textCell(value: String, style: Int = STYLE_NORMAL): Cell = Cell.Text(value, style)
    private fun headerCell(value: String): Cell = Cell.Text(value, STYLE_HEADER)
    private fun moneyCell(minor: Long): Cell = Cell.Number(BigDecimal.valueOf(minor, 2).toPlainString(), STYLE_MONEY)
    private fun countCell(value: Int): Cell = Cell.Number(value.toString())

    private fun buildSheets(
        items: List<RenewalItem>,
        priceHistory: List<PriceHistoryItem>,
        today: LocalDate
    ): List<Sheet> {
        val year = today.year
        val lastYear = year - 1
        val start = LocalDate.of(lastYear, 1, 1)
        val end = LocalDate.of(year, 12, 31)
        val occ = occurrences(items, start, end, today)

        val currencies = items.map { it.currencyCode }.distinct().sortedWith(
            compareByDescending<String> { code -> occ.filter { it.currencyCode == code }.sumOf { it.amountMinor } }
                .thenBy { it }
        )

        // --- Summary -----------------------------------------------------------
        val summary = mutableListOf<List<Cell>>()
        summary += listOf(textCell("Renewals spend report", STYLE_TITLE))
        summary += listOf(textCell("Generated"), textCell(today.toString()))
        summary += listOf(textCell("Coverage"), textCell("$start to $end (last year through end of current year)"))
        summary += listOf(
            textCell("Items"), Cell.Number(items.size.toString()),
            textCell("Scheduled charges in window"), Cell.Number(occ.size.toString())
        )
        summary.add(emptyList())
        summary += listOf(textCell("Spend by currency", STYLE_SECTION))
        summary += listOf(
            headerCell("Currency"), headerCell("Period"), headerCell("Basis"),
            headerCell("Total"), headerCell("Charges")
        )
        currencies.forEach { code ->
            val inCode = occ.filter { it.currencyCode == code }
            val lastYearOcc = inCode.filter { it.date.year == lastYear }
            val pastThisYear = inCode.filter { it.date.year == year && !it.predicted }
            val restOfYear = inCode.filter { it.date.year == year && it.predicted }
            summary += currencyRow(code, "Last year ($lastYear)", "Past schedule", lastYearOcc)
            summary += currencyRow(code, "This year so far", "Past schedule", pastThisYear)
            summary += currencyRow(code, "Rest of $year", "Predicted", restOfYear)
            summary += currencyRow(code, "This year total", "Past + predicted", pastThisYear + restOfYear)
        }

        val activeCurrencies = currencies.filter { code -> occ.any { it.currencyCode == code && it.date.year == year } }
        summary.add(emptyList())
        summary += listOf(textCell("Monthly breakdown ($year)", STYLE_SECTION))
        summary += listOf(
            headerCell("Month"), headerCell("Currency"), headerCell("Past"),
            headerCell("Predicted"), headerCell("Total"), headerCell("Charges")
        )
        if (activeCurrencies.isEmpty()) {
            summary += listOf(textCell("No charges scheduled in $year."))
        } else {
            (1..12).forEach { month ->
                activeCurrencies.forEach { code ->
                    val monthOcc = occ.filter {
                        it.currencyCode == code && it.date.year == year && it.date.monthValue == month
                    }
                    val past = monthOcc.filter { !it.predicted }
                    val predicted = monthOcc.filter { it.predicted }
                    summary += listOf(
                        textCell(YearMonth.of(year, month).toString()),
                        textCell(code),
                        moneyCell(past.sumOf { it.amountMinor }),
                        moneyCell(predicted.sumOf { it.amountMinor }),
                        moneyCell(monthOcc.sumOf { it.amountMinor }),
                        countCell(monthOcc.size)
                    )
                }
            }
        }

        summary.add(emptyList())
        summary += listOf(textCell("Category breakdown ($year)", STYLE_SECTION))
        summary += listOf(
            headerCell("Currency"), headerCell("Category"), headerCell("Past"),
            headerCell("Predicted"), headerCell("Total"), headerCell("Charges")
        )
        activeCurrencies.forEach { code ->
            val yearOcc = occ.filter { it.currencyCode == code && it.date.year == year }
            RenewalCategory.entries.forEach { category ->
                val catOcc = yearOcc.filter { it.item.category == category }
                if (catOcc.isNotEmpty()) {
                    val past = catOcc.filter { !it.predicted }
                    val predicted = catOcc.filter { it.predicted }
                    summary += listOf(
                        textCell(code),
                        textCell(category.label),
                        moneyCell(past.sumOf { it.amountMinor }),
                        moneyCell(predicted.sumOf { it.amountMinor }),
                        moneyCell(catOcc.sumOf { it.amountMinor }),
                        countCell(catOcc.size)
                    )
                }
            }
        }
        val summarySheet = Sheet(
            name = "Summary",
            rows = summary,
            columnWidths = listOf(26.0, 24.0, 20.0, 16.0, 12.0, 12.0),
            freezeRows = 0
        )

        // --- Renewals ----------------------------------------------------------
        val renewals = mutableListOf<List<Cell>>()
        renewals += listOf(
            "Name", "Category", "Recurrence", "Cost", "Currency", "Start date", "Next renewal",
            "Status", "Cancelled on", "Cancel reason", "Reminder lead days", "Notes"
        ).map { headerCell(it) }
        items.sortedWith(compareBy({ it.name.lowercase() }, { it.id })).forEach { item ->
            renewals += listOf(
                textCell(item.name),
                textCell(item.category.label),
                textCell(recurrenceLabel(item)),
                moneyCell(item.costMinor),
                textCell(item.currencyCode),
                textCell(LocalDate.ofEpochDay(item.startEpochDay).toString()),
                textCell(LocalDate.ofEpochDay(item.nextRenewalEpochDay).toString()),
                textCell(statusLabel(item)),
                textCell(item.cancelledAtEpochDay?.let { LocalDate.ofEpochDay(it).toString() }.orEmpty()),
                textCell(item.cancelReason.orEmpty()),
                countCell(item.reminderLeadDays),
                textCell(item.notes.orEmpty())
            )
        }
        if (items.isEmpty()) renewals += listOf(textCell("No items yet."))
        val renewalsSheet = Sheet(
            name = "Renewals",
            rows = renewals,
            columnWidths = listOf(26.0, 14.0, 13.0, 12.0, 10.0, 12.0, 12.0, 10.0, 12.0, 20.0, 10.0, 32.0),
            freezeRows = 1
        )

        // --- Schedule ----------------------------------------------------------
        val schedule = mutableListOf<List<Cell>>()
        schedule += listOf("Date", "Month", "Name", "Category", "Currency", "Type", "Amount")
            .map { headerCell(it) }
        occ.forEach { occurrence ->
            schedule += listOf(
                textCell(occurrence.date.toString()),
                textCell(YearMonth.from(occurrence.date).toString()),
                textCell(occurrence.item.name),
                textCell(occurrence.item.category.label),
                textCell(occurrence.currencyCode),
                textCell(if (occurrence.predicted) "Predicted" else "Past"),
                moneyCell(occurrence.amountMinor)
            )
        }
        if (occ.isEmpty()) schedule += listOf(textCell("No charges scheduled in this window."))
        val scheduleSheet = Sheet(
            name = "Schedule",
            rows = schedule,
            columnWidths = listOf(12.0, 10.0, 26.0, 14.0, 10.0, 11.0, 12.0),
            freezeRows = 1
        )

        // --- Price history -----------------------------------------------------
        val names = items.associateBy { it.id }
        val price = mutableListOf<List<Cell>>()
        price += listOf("Recorded date", "Item", "Amount", "Currency").map { headerCell(it) }
        priceHistory.sortedBy { it.recordedAtEpochMs }.forEach { entry ->
            val date = Instant.ofEpochMilli(entry.recordedAtEpochMs)
                .atZone(ZoneId.systemDefault())
                .toLocalDate()
                .toString()
            price += listOf(
                textCell(date),
                textCell(names[entry.itemId]?.name ?: "Item #${entry.itemId}"),
                moneyCell(entry.costMinor),
                textCell(entry.currencyCode)
            )
        }
        if (priceHistory.isEmpty()) price += listOf(textCell("No price history recorded yet."))
        val priceSheet = Sheet(
            name = "Price history",
            rows = price,
            columnWidths = listOf(14.0, 26.0, 12.0, 10.0),
            freezeRows = 1
        )

        return listOf(summarySheet, renewalsSheet, scheduleSheet, priceSheet)
    }

    private fun currencyRow(code: String, period: String, basis: String, list: List<Occurrence>): List<Cell> =
        listOf(
            textCell(code),
            textCell(period),
            textCell(basis),
            moneyCell(list.sumOf { it.amountMinor }),
            countCell(list.size)
        )

    private fun recurrenceLabel(item: RenewalItem): String = when (item.recurrence) {
        Recurrence.WEEKLY -> "Weekly"
        Recurrence.MONTHLY -> "Monthly"
        Recurrence.YEARLY -> "Yearly"
        Recurrence.CUSTOM_DAYS -> "Every ${item.customDays ?: 30} days"
        Recurrence.ONE_TIME -> "One-time"
    }

    private fun statusLabel(item: RenewalItem): String = when {
        item.isCancelled -> "Cancelled"
        !item.isActive -> "Paused"
        else -> "Active"
    }

    // -------------------------------------------------------------------------
    // OOXML packaging
    // -------------------------------------------------------------------------

    private const val XML_HEADER = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"

    private fun writeXlsx(sheets: List<Sheet>): ByteArray {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            fun put(name: String, content: String) {
                zip.putNextEntry(ZipEntry(name))
                zip.write(content.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
            put("[Content_Types].xml", contentTypesXml(sheets))
            put("_rels/.rels", rootRelsXml())
            put("xl/workbook.xml", workbookXml(sheets))
            put("xl/_rels/workbook.xml.rels", workbookRelsXml(sheets))
            put("xl/styles.xml", STYLES_XML)
            sheets.forEachIndexed { index, sheet ->
                put("xl/worksheets/sheet${index + 1}.xml", sheetXml(sheet))
            }
        }
        return out.toByteArray()
    }

    private fun contentTypesXml(sheets: List<Sheet>): String = buildString {
        append(XML_HEADER)
        append("<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">")
        append("<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>")
        append("<Default Extension=\"xml\" ContentType=\"application/xml\"/>")
        append("<Override PartName=\"/xl/workbook.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml\"/>")
        append("<Override PartName=\"/xl/styles.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml\"/>")
        sheets.forEachIndexed { index, _ ->
            append("<Override PartName=\"/xl/worksheets/sheet${index + 1}.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/>")
        }
        append("</Types>")
    }

    private fun rootRelsXml(): String = XML_HEADER +
        "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">" +
        "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" Target=\"xl/workbook.xml\"/>" +
        "</Relationships>"

    private fun workbookXml(sheets: List<Sheet>): String = buildString {
        append(XML_HEADER)
        append("<workbook xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\" ")
        append("xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\">")
        append("<sheets>")
        sheets.forEachIndexed { index, sheet ->
            append("<sheet name=\"${escapeXml(sheet.name.take(31))}\" sheetId=\"${index + 1}\" r:id=\"rId${index + 1}\"/>")
        }
        append("</sheets>")
        append("</workbook>")
    }

    private fun workbookRelsXml(sheets: List<Sheet>): String = buildString {
        append(XML_HEADER)
        append("<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">")
        sheets.forEachIndexed { index, _ ->
            append("<Relationship Id=\"rId${index + 1}\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet\" Target=\"worksheets/sheet${index + 1}.xml\"/>")
        }
        append("<Relationship Id=\"rId${sheets.size + 1}\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles\" Target=\"styles.xml\"/>")
        append("</Relationships>")
    }

    private fun sheetXml(sheet: Sheet): String = buildString {
        append(XML_HEADER)
        append("<worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\">")
        val columnCount = sheet.rows.maxOfOrNull { it.size } ?: 0
        if (sheet.rows.isNotEmpty() && columnCount > 0) {
            append("<dimension ref=\"A1:${columnName(columnCount - 1)}${sheet.rows.size}\"/>")
        }
        append("<sheetViews><sheetView workbookViewId=\"0\">")
        if (sheet.freezeRows > 0) {
            val topLeft = "A${sheet.freezeRows + 1}"
            append("<pane ySplit=\"${sheet.freezeRows}\" topLeftCell=\"$topLeft\" activePane=\"bottomLeft\" state=\"frozen\"/>")
            append("<selection pane=\"bottomLeft\" activeCell=\"$topLeft\" sqref=\"$topLeft\"/>")
        }
        append("</sheetView></sheetViews>")
        append("<sheetFormatPr defaultRowHeight=\"15\"/>")
        if (sheet.columnWidths.isNotEmpty()) {
            append("<cols>")
            sheet.columnWidths.forEachIndexed { index, width ->
                append("<col min=\"${index + 1}\" max=\"${index + 1}\" width=\"$width\" customWidth=\"1\"/>")
            }
            append("</cols>")
        }
        append("<sheetData>")
        sheet.rows.forEachIndexed { rowIndex, row ->
            val rowNumber = rowIndex + 1
            if (row.isEmpty()) {
                append("<row r=\"$rowNumber\"/>")
            } else {
                append("<row r=\"$rowNumber\">")
                row.forEachIndexed { columnIndex, cell ->
                    val reference = columnName(columnIndex) + rowNumber
                    val styleAttr = if (cell.style != STYLE_NORMAL) " s=\"${cell.style}\"" else ""
                    when (cell) {
                        is Cell.Text -> {
                            append("<c r=\"$reference\"$styleAttr t=\"inlineStr\"><is><t xml:space=\"preserve\">")
                            append(escapeXml(cell.value.take(32767)))
                            append("</t></is></c>")
                        }
                        is Cell.Number -> {
                            append("<c r=\"$reference\"$styleAttr><v>")
                            append(escapeXml(cell.value))
                            append("</v></c>")
                        }
                    }
                }
                append("</row>")
            }
        }
        append("</sheetData></worksheet>")
    }

    internal fun columnName(index: Int): String {
        var n = index + 1
        val chars = StringBuilder()
        while (n > 0) {
            val remainder = (n - 1) % 26
            chars.append(('A'.code + remainder).toChar())
            n = (n - 1) / 26
        }
        return chars.reverse().toString()
    }

    internal fun escapeXml(value: String): String = buildString(value.length) {
        value.forEach { ch ->
            when {
                ch == '&' -> append("&amp;")
                ch == '<' -> append("&lt;")
                ch == '>' -> append("&gt;")
                ch == '"' -> append("&quot;")
                ch == '\'' -> append("&apos;")
                ch == '\t' || ch == '\n' || ch == '\r' -> append(ch)
                ch.code < 0x20 -> append(' ')
                else -> append(ch)
            }
        }
    }

    private val STYLES_XML: String = XML_HEADER +
        "<styleSheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\">" +
        "<numFmts count=\"1\"><numFmt numFmtId=\"164\" formatCode=\"#,##0.00\"/></numFmts>" +
        "<fonts count=\"4\">" +
        "<font><sz val=\"11\"/><color theme=\"1\"/><name val=\"Calibri\"/><family val=\"2\"/></font>" +
        "<font><b/><sz val=\"11\"/><color theme=\"1\"/><name val=\"Calibri\"/><family val=\"2\"/></font>" +
        "<font><b/><sz val=\"14\"/><color theme=\"1\"/><name val=\"Calibri\"/><family val=\"2\"/></font>" +
        "<font><b/><sz val=\"12\"/><color theme=\"1\"/><name val=\"Calibri\"/><family val=\"2\"/></font>" +
        "</fonts>" +
        "<fills count=\"3\">" +
        "<fill><patternFill patternType=\"none\"/></fill>" +
        "<fill><patternFill patternType=\"gray125\"/></fill>" +
        "<fill><patternFill patternType=\"solid\"><fgColor rgb=\"FFE8EEF9\"/><bgColor indexed=\"64\"/></patternFill></fill>" +
        "</fills>" +
        "<borders count=\"1\"><border><left/><right/><top/><bottom/><diagonal/></border></borders>" +
        "<cellStyleXfs count=\"1\"><xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\"/></cellStyleXfs>" +
        "<cellXfs count=\"5\">" +
        "<xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\" xfId=\"0\"/>" +
        "<xf numFmtId=\"0\" fontId=\"1\" fillId=\"2\" borderId=\"0\" xfId=\"0\" applyFont=\"1\" applyFill=\"1\"/>" +
        "<xf numFmtId=\"164\" fontId=\"0\" fillId=\"0\" borderId=\"0\" xfId=\"0\" applyNumberFormat=\"1\"/>" +
        "<xf numFmtId=\"0\" fontId=\"2\" fillId=\"0\" borderId=\"0\" xfId=\"0\" applyFont=\"1\"/>" +
        "<xf numFmtId=\"0\" fontId=\"3\" fillId=\"0\" borderId=\"0\" xfId=\"0\" applyFont=\"1\"/>" +
        "</cellXfs>" +
        "<cellStyles count=\"1\"><cellStyle name=\"Normal\" xfId=\"0\" builtinId=\"0\"/></cellStyles>" +
        "</styleSheet>"
}
