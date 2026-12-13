package com.app.myapplication.domain

import java.time.LocalDate

data class OcrResult(
    val name: String?,
    val costMinor: Long?,
    val currencyCode: String?,
    val dateEpochDay: Long?
)

object OcrParser {
    private val currencySymbols = mapOf(
        "$" to "USD", "€" to "EUR", "£" to "GBP", "₹" to "INR",
        "¥" to "JPY", "A$" to "AUD", "C$" to "CAD"
    )
    private val isoDate = Regex("""(\d{4})-(\d{1,2})-(\d{1,2})""")
    private val slashDate = Regex("""(\d{1,2})/(\d{1,2})/(\d{4})""")
    private val money = Regex("""[$€£₹¥]?\s*(\d{1,3}(?:[.,]\d{3})*[.,]\d{2}|\d+[.,]\d{2}|\d+)""")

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

    private fun pickName(lines: List<String>): String? {
        val keywords = listOf("subscription", "renew", "trial", "premium", "membership", "plan")
        val withKeyword = lines.firstOrNull { line ->
            val lower = line.lowercase()
            keywords.any { it in lower } && money.find(line) == null
        }
        val candidate = withKeyword ?: lines.firstOrNull { money.find(it) == null && isoDate.find(it) == null && slashDate.find(it) == null }
        val cleaned = candidate?.replace(Regex("^[^A-Za-z]+") , "")?.trim()
        return cleaned?.takeIf { it.length in 2..Validation.MAX_NAME_LEN && Validation.validateName(it) == null }
    }

    private fun pickCost(lines: List<String>): Long? {
        val keywords = listOf("total", "amount", "price", "cost", "charged", "payment", "/month", "per month", "monthly")
        val scored = lines.mapNotNull { line ->
            val match = money.find(line) ?: return@mapNotNull null
            val raw = match.groupValues[1].replace(" ", "")
            val minor = parseAmount(raw) ?: return@mapNotNull null
            if (minor <= 0L) return@mapNotNull null
            val lower = line.lowercase()
            var score = 0
            if (keywords.any { it in lower }) score += 2
            if (line.any { it in "$€£₹¥" }) score += 1
            if (money.findAll(line).count() > 1) score -= 1
            minor to score
        }
        if (scored.isEmpty()) return null
        val bestScore = scored.maxOf { it.second }
        val candidates = scored.filter { it.second == bestScore }.map { it.first }
        // Largest amount at the best score avoids picking a stray small number.
        return candidates.maxOrNull()?.takeIf { it <= Validation.MAX_COST_MINOR }
    }

    private fun parseAmount(raw: String): Long? {
        val lastDot = raw.lastIndexOf('.')
        val lastComma = raw.lastIndexOf(',')
        val sep = maxOf(lastDot, lastComma)
        if (sep <= 0) return raw.toLongOrNull()?.let { it * 100L }
        val frac = raw.substring(sep + 1)
        if (frac.length != 2) return null
        val whole = raw.substring(0, sep).replace(".", "").replace(",", "")
        val wholeVal = whole.toLongOrNull() ?: return null
        val fracVal = frac.toLongOrNull() ?: return null
        return wholeVal * 100L + fracVal
    }

    private fun pickCurrency(lines: List<String>): String? {
        val text = lines.joinToString(" ")
        for ((symbol, code) in currencySymbols) {
            if (symbol in text) return code
        }
        val isoCodes = listOf("USD","EUR","GBP","INR","JPY","AUD","CAD","CHF","CNY","SGD","NZD","SEK","NOK","DKK")
        for (code in isoCodes) {
            if (Regex("\\b$code\\b").containsMatchIn(text)) return code
        }
        return null
    }

    private fun pickDate(lines: List<String>): Long? {
        val keywords = listOf("renew", "expires", "expiry", "next", "due", "end", "trial")
        var best: LocalDate? = null
        var bestScore = -1
        for (line in lines) {
            val date = isoDate.find(line)?.let { m ->
                runCatching { LocalDate.of(m.groupValues[1].toInt(), m.groupValues[2].toInt(), m.groupValues[3].toInt()) }.getOrNull()
            } ?: slashDate.find(line)?.let { m ->
                runCatching { LocalDate.of(m.groupValues[3].toInt(), m.groupValues[2].toInt(), m.groupValues[1].toInt()) }.getOrNull()
            }
            if (date == null) continue
            val lower = line.lowercase()
            val score = if (keywords.any { it in lower }) 2 else 0
            if (score > bestScore) { bestScore = score; best = date }
        }
        return best?.toEpochDay()
    }

    internal val endMarker = true
}