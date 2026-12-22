package com.app.myapplication.domain

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/**
 * Pure reminder planning shared by the scheduler and unit tests. Each item can have several
 * lead-day reminders at a chosen local time of day.
 */
object ReminderPlan {
    const val DEFAULT_TIME_MINUTES = 9 * 60
    const val MAX_LEAD_DAYS = 30

    data class Slot(val leadDays: Int, val triggerAt: Instant, val immediate: Boolean)

    fun sanitizeTimeMinutes(minutes: Int): Int = minutes.coerceIn(0, 23 * 60 + 59)

    /** Parses the CSV extra-leads column, keeping only valid 0..30 values. */
    fun parseExtraCsv(csv: String?): List<Int> {
        if (csv.isNullOrBlank()) return emptyList()
        return csv.split(',')
            .mapNotNull { it.trim().toIntOrNull() }
            .filter { it in 0..MAX_LEAD_DAYS }
            .distinct()
            .sorted()
    }

    /** All reminder lead days for an item, distinct and ascending (always includes the primary). */
    fun allLeadDays(primaryLeadDays: Int, extraCsv: String?): List<Int> {
        val primary = primaryLeadDays.coerceIn(0, MAX_LEAD_DAYS)
        return (listOf(primary) + parseExtraCsv(extraCsv)).distinct().sorted()
    }

    /** Splits a selected lead set into the persisted primary lead and CSV of the rest. */
    fun encodeLeads(selected: Collection<Int>, preferredPrimary: Int? = null): Pair<Int, String> {
        val safe = selected.map { it.coerceIn(0, MAX_LEAD_DAYS) }.distinct().sorted()
        if (safe.isEmpty()) return 0 to ""
        val primary = preferredPrimary?.takeIf { it in safe && it in 0..MAX_LEAD_DAYS } ?: safe.first()
        val extras = safe.filter { it != primary }
        return primary to extras.joinToString(",")
    }

    /**
     * Plans concrete trigger instants for every lead day of an item.
     *
     * A lead whose reminder falls before today is clamped to today (existing behaviour). When
     * several slots resolve to "now or earlier", only one immediate reminder is kept so a
     * multi-reminder item cannot spam duplicate alerts at once; future slots are all kept.
     */
    fun plan(
        nextRenewal: LocalDate,
        leadDays: Collection<Int>,
        timeMinutes: Int,
        zone: ZoneId,
        now: Instant = Instant.now(),
        primaryLeadDays: Int? = null
    ): List<Slot> {
        val leads = leadDays.map { it.coerceIn(0, MAX_LEAD_DAYS) }.distinct().sortedDescending()
        if (leads.isEmpty()) return emptyList()
        val today = now.atZone(zone).toLocalDate()
        val safeTime = sanitizeTimeMinutes(timeMinutes)
        val time = LocalTime.of(safeTime / 60, safeTime % 60)

        // Several leads can clamp onto today when the renewal is near; keep one slot per
        // resolved day (preferring the primary lead) so one item never double-alerts.
        val groups = LinkedHashMap<LocalDate, MutableList<Int>>()
        leads.forEach { lead ->
            val target = nextRenewal.minusDays(lead.toLong())
            val day = if (target.isBefore(today)) today else target
            groups.getOrPut(day) { mutableListOf() }.add(lead)
        }
        data class Raw(val lead: Int, val trigger: Instant, val past: Boolean)
        val raw = groups.map { (day, dayLeads) ->
            val lead = primaryLeadDays?.takeIf { it in dayLeads } ?: dayLeads.first()
            val trigger = day.atTime(time).atZone(zone).toInstant()
            Raw(lead, trigger, !trigger.isAfter(now))
        }
        val futures = raw.filter { !it.past }
        val pastSlots = raw.filter { it.past }
        val out = futures.map { Slot(it.lead, it.trigger, immediate = false) }.toMutableList()
        if (pastSlots.isNotEmpty()) {
            val preferred = primaryLeadDays?.let { p -> pastSlots.firstOrNull { it.lead == p } } ?: pastSlots.first()
            out.add(Slot(preferred.lead, now, immediate = true))
        }
        return out.sortedWith(compareBy({ it.triggerAt }, { -it.leadDays }))
    }

    /** Locale-aware time-of-day formatting (24h or short 12h style). */
    fun formatTime(minutes: Int, is24Hour: Boolean, locale: java.util.Locale = java.util.Locale.getDefault()): String {
        val safe = sanitizeTimeMinutes(minutes)
        val time = LocalTime.of(safe / 60, safe % 60)
        val pattern = if (is24Hour) "HH:mm" else "h:mm a"
        return time.format(java.time.format.DateTimeFormatter.ofPattern(pattern, locale))
    }
}
