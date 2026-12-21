package com.app.myapplication.domain

import java.time.LocalDate
import java.time.Month
import java.time.temporal.ChronoUnit

data class OcrResult(
    val name: String?,
    val costMinor: Long?,
    val currencyCode: String?,
    val dateEpochDay: Long?
)

/**
 * Heuristic parser for text returned by on-device ML Kit OCR.
 *
 * Receipts are noisy: totals share lines with tax, card numbers and dates look like money, and
 * the merchant name is rarely labelled. This parser masks date/time/card noise before hunting
 * for amounts, scores each amount by nearby words and formatting, and only keeps plausible
 * values. It is deliberately pure so every rule is unit-testable.
 */
object OcrParser {
    private const val CURRENCY_CHARS = "\u0024\u20AC\u00A3\u20B9\u00A5\u20A9\u20BD\u20BA\u20B4\u0E3F\u20AB"

    /** Longest/most specific symbol first so "CA$" is not read as "A$". */
    private val currencySymbols = listOf(
        "US$" to "USD", "AU$" to "AUD", "CA$" to "CAD", "C$" to "CAD", "A$" to "AUD",
        "HK$" to "HKD", "NZ$" to "NZD", "S$" to "SGD", "R$" to "BRL",
        "\u0024" to "USD", "\u20AC" to "EUR", "\u00A3" to "GBP", "\u20B9" to "INR",
        "\u00A5" to "JPY", "\u20A9" to "KRW", "\u20BD" to "RUB", "\u20BA" to "TRY",
        "\u20B4" to "UAH", "\u0E3F" to "THB", "\u20AB" to "VND"
    )
    private val isoCurrencyCodes = listOf(
        "USD", "EUR", "GBP", "INR", "JPY", "AUD", "CAD", "CHF", "CNY", "SGD",
        "NZD", "SEK", "NOK", "DKK", "HKD", "BRL", "MXN", "ZAR", "PLN", "KRW", "RUB", "TRY"
    )

    /** Captures only the numeric part; an optional symbol/code prefix is consumed but not captured. */
    private val amount = Regex(
        "(?<![\\d.,/])(?:[A-Z]{0,2}[" + CURRENCY_CHARS + "]\\s*)?" +
            "(\\d{1,3}(?:[ ,.\\u00A0]\\d{3})*(?:[.,]\\d{2})|\\d+[.,]\\d{2}|\\d{1,7})(?![\\d/])"
    )

    private val dateNoise = Regex("""\d{1,4}[-/.]\d{1,2}[-/.]\d{1,4}""")
    private val timeNoise = Regex("""\d{1,2}:\d{2}(?::\d{2})?""")
    private val cardNoise = Regex("""\b\d{4}[ -]?\d{4}[ -]?\d{4}[ -]?\d{4}\b""")

    private val isoDate = Regex("""(\d{4})-(\d{1,2})-(\d{1,2})""")
    private val numericDate = Regex("""(\d{1,2})[/.-](\d{1,2})[/.-](\d{4})""")
    private val dayMonthNameYear = Regex("""(\d{1,2})\s+([A-Za-z]{3,9})\.?,?\s+(\d{4})""")
    private val monthNameDayYear = Regex("""([A-Za-z]{3,9})\.?\s+(\d{1,2}),?\s+(\d{4})""")

    private val strongCostWords = listOf(
        "grand total", "total due", "amount due", "balance due", "total paid", "total",
        "amount charged", "you pay", "charged", "payment", "price", "cost"
    )
    private val mediumCostWords = listOf("subtotal", "sub total", "monthly", "per month", "/month", "plan")
    private val negativeCostWords = listOf(
        "tax", "vat", "gst", "tip", "discount", "savings", "shipping", "change", "cash",
        "balance", "qty", "quantity", "item", "card", "ending", "exp", "refund", "credit"
    )
    private val nameStopWords = listOf(
        "receipt", "invoice", "order", "total", "tax", "subtotal", "sub total", "payment",
        "card", "cash", "change", "balance", "qty", "item", "thank", "date", "time",
        "phone", "tel", "address", "vat", "gst", "customer", "copy", "store", "terminal"
    )
    private val renewalDateWords = listOf("renew", "expires", "expiry", "next", "due", "trial", "ends", "end")
    private val cardExpiryWords = listOf("valid thru", "valid until", "exp", "expiry date")

    private val monthNames = mapOf(
        "JAN" to Month.JANUARY, "FEB" to Month.FEBRUARY, "MAR" to Month.MARCH,
        "APR" to Month.APRIL, "MAY" to Month.MAY, "JUN" to Month.JUNE,
        "JUL" to Month.JULY, "AUG" to Month.AUGUST, "SEP" to Month.SEPTEMBER,
        "OCT" to Month.OCTOBER, "NOV" to Month.NOVEMBER, "DEC" to Month.DECEMBER
    )

    fun parse(lines: List<String>): OcrResult {
        val nonBlank = lines.map { it.trim() }.filter { it.isNotEmpty() }
        if (nonBlank.isEmpty()) return OcrResult(null, null, null, null)
        return OcrResult(
            name = pickName(nonBlank),
            costMinor = pickCost(nonBlank),
            currencyCode = pickCurrency(nonBlank),
            dateEpochDay = pickDate(nonBlank)
        )
    }

    // ------------------------------------------------------------------ name

    private fun pickName(lines: List<String>): String? {
        val candidates = lines.take(10).mapNotNull { line ->
            val cleaned = line
                .replace(Regex("""\s{2,}"""), " ")
                .trim(' ', '-', '*', '|', '#', ':', '.')
            val lower = cleaned.lowercase()
            if (cleaned.length < 2) return@mapNotNull null
            if (amount.containsMatchIn(cleaned) || isoDate.containsMatchIn(cleaned) || numericDate.containsMatchIn(cleaned)) {
                return@mapNotNull null
            }
            if (cleaned.count { it.isDigit() } > cleaned.count { it.isLetter() }) return@mapNotNull null
            if (nameStopWords.any { word -> Regex("\\b" + Regex.escape(word) + "\\b").containsMatchIn(lower) }) {
                return@mapNotNull null
            }
            if (cleaned.count { it.isLetter() } < 2) return@mapNotNull null
            cleaned
        }
        val best = candidates.firstOrNull { line ->
            val lower = line.lowercase()
            listOf("subscription", "renew", "trial", "premium", "membership", "plan", "netflix",
                "spotify", "youtube", "google", "apple", "amazon", "microsoft", "adobe")
                .any { it in lower }
        } ?: candidates.firstOrNull()
        val cleaned = best?.replace(Regex("^[^A-Za-z0-9]+"), "")?.trim()
        return cleaned
            ?.take(Validation.MAX_NAME_LEN)
            ?.trim()
            ?.takeIf { it.length >= 2 && Validation.validateName(it) == null }
    }

    // ------------------------------------------------------------------ cost

    private fun pickCost(lines: List<String>): Long? {
        data class Candidate(val minor: Long, val score: Int)

        val candidates = mutableListOf<Candidate>()
        lines.forEachIndexed { lineIndex, line ->
            val masked = maskNoise(line)
            val matches = amount.findAll(masked).toList()
            if (matches.isEmpty()) return@forEachIndexed
            val lower = line.lowercase()
            // On a line with several numbers ("Tax 1.20 Total 13.20") the total is usually last.
            val chosen = if ("total" in lower && matches.size > 1) matches.last() else matches.first()
            val raw = chosen.groupValues[1].replace(" ", "").replace("\u00A0", "")
            val minor = parseAmount(raw) ?: return@forEachIndexed
            if (minor <= 0L || minor > Validation.MAX_COST_MINOR) return@forEachIndexed
            val hasSymbol = chosen.value.any { it in CURRENCY_CHARS } ||
                isoCurrencyCodes.any { code -> Regex("\\b$code\\b").containsMatchIn(line.uppercase()) }
            val hasFraction = raw.substringAfterLast('.', "").length == 2 ||
                raw.substringAfterLast(',', "").length == 2
            val bareInteger = !raw.contains('.') && !raw.contains(',')
            if (bareInteger && !hasSymbol && raw.length == 4 && raw.toIntOrNull()?.let { it in 1900..2100 } == true) {
                return@forEachIndexed // a year, not a price
            }
            var score = 0
            if (strongCostWords.any { word -> Regex("\\b" + Regex.escape(word) + "\\b").containsMatchIn(lower) }) score += 3
            if (mediumCostWords.any { it in lower }) score += 1
            if (negativeCostWords.any { word -> Regex("\\b" + Regex.escape(word) + "\\b").containsMatchIn(lower) }) score -= 3
            if (hasSymbol) score += 2
            if (hasFraction) score += 1
            if (matches.size > 1) score -= 1
            if (bareInteger) score -= 1
            if (lineIndex >= lines.size - 4) score += 1 // totals sit near the bottom
            if (lower.contains('%')) score -= 2
            candidates += Candidate(minor, score)
        }
        val best = candidates.maxWithOrNull(compareBy<Candidate> { it.score }.thenBy { it.minor })
            ?: return null
        return best.minor.takeIf { best.score >= 0 }
    }

    /**
     * Turns "1,299.00", "1299,00" or "1299" into minor units. A single separator followed by
     * exactly two digits is decimal; otherwise separators are thousands groups.
     */
    private fun parseAmount(raw: String): Long? {
        if (raw.isBlank()) return null
        val clean = raw.trim()
        val lastDot = clean.lastIndexOf('.')
        val lastComma = clean.lastIndexOf(',')
        val sep = maxOf(lastDot, lastComma)
        if (sep <= 0) return clean.toLongOrNull()?.let { it * 100L }
        val frac = clean.substring(sep + 1)
        if (frac.length == 3 && clean.substring(0, sep).any { it.isDigit() }) {
            // Thousands group such as "1,299".
            return clean.filter { it.isDigit() }.toLongOrNull()?.times(100L)
        }
        if (frac.length != 2) return null
        val whole = clean.substring(0, sep).filter { it.isDigit() }
        val fracVal = frac.toLongOrNull() ?: return null
        val wholeVal = whole.toLongOrNull() ?: return null
        return wholeVal * 100L + fracVal
    }

    // -------------------------------------------------------------- currency

    private fun pickCurrency(lines: List<String>): String? {
        val text = lines.joinToString(" ")
        currencySymbols.forEach { (symbol, code) -> if (text.contains(symbol)) return code }
        val upper = text.uppercase()
        isoCurrencyCodes.forEach { code ->
            if (Regex("\\b$code\\b").containsMatchIn(upper)) return code
        }
        return null
    }

    // ------------------------------------------------------------------ date

    private fun pickDate(lines: List<String>): Long? {
        val today = LocalDate.now()
        data class Candidate(val date: LocalDate, val score: Int)

        val candidates = lines.mapNotNull { line ->
            val dates = extractDates(line)
            if (dates.isEmpty()) return@mapNotNull null
            val lower = line.lowercase()
            var score = 0
            if (renewalDateWords.any { word -> Regex("\\b" + Regex.escape(word) + "\\w*").containsMatchIn(lower) }) score += 3
            if (cardExpiryWords.any { word -> lower.contains(word) }) score -= 3
            val future = dates.filter { !it.isBefore(today) }
            val date = future.minOrNull() ?: dates.maxOrNull()!!
            if (date.isAfter(today) || date.isEqual(today)) score += 1
            if (ChronoUnit.DAYS.between(today, date) > 366 * 3) score -= 1
            Candidate(date, score)
        }
        val best = candidates.maxWithOrNull(compareBy<Candidate> { it.score }.thenBy { it.date })
        return best?.date?.toEpochDay()
    }

    private fun extractDates(line: String): List<LocalDate> {
        val found = mutableListOf<LocalDate>()
        isoDate.findAll(line).forEach { m ->
            safeDate(m.groupValues[1].toIntOrNull(), m.groupValues[2].toIntOrNull(), m.groupValues[3].toIntOrNull())?.let(found::add)
        }
        numericDate.findAll(line).forEach { m ->
            val first = m.groupValues[1].toIntOrNull() ?: return@forEach
            val second = m.groupValues[2].toIntOrNull() ?: return@forEach
            val year = m.groupValues[3].toIntOrNull() ?: return@forEach
            // dd/mm is the common receipt convention; swap only when that reading is impossible.
            val (day, month) = if (second > 12 && first <= 12) second to first else first to second
            safeDate(year, month, day)?.let(found::add)
        }
        dayMonthNameYear.findAll(line).forEach { m ->
            val month = monthOf(m.groupValues[2]) ?: return@forEach
            safeDate(m.groupValues[3].toIntOrNull(), month.value, m.groupValues[1].toIntOrNull())?.let(found::add)
        }
        monthNameDayYear.findAll(line).forEach { m ->
            val month = monthOf(m.groupValues[1]) ?: return@forEach
            safeDate(m.groupValues[3].toIntOrNull(), month.value, m.groupValues[2].toIntOrNull())?.let(found::add)
        }
        return found.distinct()
    }

    private fun monthOf(raw: String): Month? {
        val key = raw.uppercase().filter { it.isLetter() }.take(3)
        return monthNames[key]
    }

    private fun safeDate(year: Int?, month: Int?, day: Int?): LocalDate? {
        if (year == null || month == null || day == null) return null
        if (year !in 2000..2100) return null
        return runCatching { LocalDate.of(year, month, day) }.getOrNull()
    }

    private fun maskNoise(line: String): String = line
        .let { cardNoise.replace(it, " ") }
        .let { dateNoise.replace(it, " ") }
        .let { timeNoise.replace(it, " ") }
}
