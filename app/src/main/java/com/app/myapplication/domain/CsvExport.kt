package com.app.myapplication.domain

import com.app.myapplication.data.RenewalItem
import java.time.LocalDate

/** Spreadsheet-friendly CSV export. Pure/JVM-safe; amounts are plain decimals in major units. */
object CsvExport {
    val HEADER = listOf(
        "name", "category", "recurrence", "cost", "currency", "next_date", "start_date",
        "custom_days", "reminder_lead_days", "active", "notes", "template"
    )

    fun export(items: List<RenewalItem>): String = buildString {
        append(HEADER.joinToString(","))
        append("\r\n")
        items.forEach { item ->
            val row = listOf(
                item.name,
                item.category.name,
                item.recurrence.name,
                MoneyUtils.minorToText(item.costMinor),
                item.currencyCode,
                LocalDate.ofEpochDay(item.nextRenewalEpochDay).toString(),
                LocalDate.ofEpochDay(item.startEpochDay).toString(),
                item.customDays?.toString().orEmpty(),
                item.reminderLeadDays.toString(),
                if (item.isActive) "true" else "false",
                item.notes.orEmpty(),
                item.templateKey.orEmpty()
            )
            append(row.joinToString(",") { escape(it) })
            append("\r\n")
        }
    }

    internal fun escape(value: String): String {
        val startsFormula = value.firstOrNull() in listOf('=', '@', '+', '-')
        val guarded = if (startsFormula) "'" + value else value
        val needsQuotes = guarded.any { it == ',' || it == '"' || it == '\n' || it == '\r' }
        return if (needsQuotes) "\"" + guarded.replace("\"", "\"\"") + "\"" else guarded
    }
}
