package com.app.myapplication.domain

import com.app.myapplication.data.RenewalItem
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

object CalendarOccurrences {

    data class Occurrence(val date: LocalDate, val item: RenewalItem)

    /** Summary of an item that fires more than once in a calendar month (e.g. weekly items). */
    data class ItemMonthSummary(
        val item: RenewalItem,
        val count: Int,
        val totalMinor: Long
    )

    data class MonthSummary(
        val month: YearMonth,
        val byDay: Map<LocalDate, List<Occurrence>>,
        val totalMinorByCurrency: Map<String, Long>,
        val repeats: List<ItemMonthSummary> = emptyList()
    )

    fun occurrencesInMonth(items: List<RenewalItem>, month: YearMonth): List<Occurrence> {
        val start = month.atDay(1)
        val end = month.atEndOfMonth()
        val out = mutableListOf<Occurrence>()
        for (item in items) {
            if (!item.isActive) continue
            val anchor = LocalDate.ofEpochDay(item.nextRenewalEpochDay)
            val anchorDay = RenewalAnchor.anchorDay(item)
            when (item.recurrence) {
                Recurrence.ONE_TIME -> {
                    if (!anchor.isBefore(start) && !anchor.isAfter(end)) out += Occurrence(anchor, item)
                }
                Recurrence.WEEKLY, Recurrence.CUSTOM_DAYS -> {
                    val stepDays = if (item.recurrence == Recurrence.WEEKLY) 7L else (item.customDays?.toLong() ?: 30L).coerceAtLeast(1L)
                    var date = anchor
                    val gap = ChronoUnit.DAYS.between(anchor, start)
                    if (gap > 0L) {
                        val skip = gap / stepDays
                        if (skip > 0L) date = date.plusDays(skip * stepDays)
                        while (date.isBefore(start)) date = date.plusDays(stepDays)
                    }
                    while (!date.isAfter(end)) {
                        if (!date.isBefore(start)) out += Occurrence(date, item)
                        date = date.plusDays(stepDays)
                    }
                }
                Recurrence.MONTHLY -> {
                    var date = anchor
                    while (date.isBefore(start)) {
                        val next = DateUtils.advance(date, Recurrence.MONTHLY, anchorDayOfMonth = anchorDay) ?: break
                        if (next == date) break
                        date = next
                    }
                    while (!date.isAfter(end)) {
                        if (!date.isBefore(start)) out += Occurrence(date, item)
                        val next = DateUtils.advance(date, Recurrence.MONTHLY, anchorDayOfMonth = anchorDay) ?: break
                        if (next == date) break
                        date = next
                    }
                }
                Recurrence.YEARLY -> {
                    var year = anchor.year - 1
                    if (anchor.isBefore(start)) {
                        val candidateYear = start.year - 1
                        if (candidateYear > year) year = candidateYear
                    }
                    while (true) {
                        val firstOfTargetMonth = LocalDate.of(year, anchor.month, 1)
                        val d = firstOfTargetMonth.withDayOfMonth(anchorDay.coerceIn(1, firstOfTargetMonth.lengthOfMonth()))
                        if (d.isAfter(end) && year > end.year) break
                        if (!d.isBefore(start) && !d.isAfter(end)) out += Occurrence(d, item)
                        year++
                        if (year > end.year + 1) break
                    }
                }
            }
        }
        return out.sortedWith(compareBy<Occurrence> { it.date }.thenBy { it.item.name.lowercase() })
    }

    fun summarize(items: List<RenewalItem>, month: YearMonth): MonthSummary {
        val occ = occurrencesInMonth(items, month)
        val byDay = occ.groupBy { it.date }
        val totals = occ.filter { it.item.costMinor > 0L }.groupBy { it.item.currencyCode }.mapValues { (_, list) -> list.sumOf { it.item.costMinor } }
        val repeats = occ.groupBy { it.item.id }
            .values
            .filter { it.size >= 2 }
            .map { group ->
                val sample = group.first().item
                ItemMonthSummary(
                    item = sample,
                    count = group.size,
                    totalMinor = if (sample.costMinor > 0L) sample.costMinor * group.size else 0L
                )
            }
            .sortedWith(compareByDescending<ItemMonthSummary> { it.totalMinor }.thenBy { it.item.name.lowercase() })
        return MonthSummary(month, byDay, totals, repeats)
    }
}