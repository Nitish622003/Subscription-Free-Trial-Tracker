package com.app.myapplication.domain

import com.app.myapplication.data.TEMPLATES
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

data class ParsedDraft(
    val name: String?,
    val costMinor: Long?,
    val currencyCode: String?,
    val epochDay: Long?
)

object NotificationParser {
    private val keywords = listOf(
        "subscription", "renew", "charged", "payment", "billed", "invoice",
        "receipt", "trial", "premium", "purchase", "renews on"
    )

    fun parse(title: String, text: String, packageName: String): ParsedDraft? {
        val combined = (title + " " + text).lowercase(Locale.ENGLISH)
        if (keywords.none { it in combined }) return null
        return ParsedDraft(
            name = pickName(title, text),
            costMinor = pickAmount(text).minor,
            currencyCode = pickCurrency(pickAmount(text).raw, text),
            epochDay = pickDate(text)
        )
    }

    private data class AmountPick(val minor: Long?, val raw: String?)

    private fun pickName(title: String, text: String): String? {
        val hay = title + " " + text
        for (t in TEMPLATES) {
            if (hay.contains(t.name, ignoreCase = true)) return t.name
        }
        val known = listOf(
            "Spotify", "Netflix", "YouTube Premium", "Disney+", "Amazon Prime",
            "ChatGPT", "Apple", "Google One", "Microsoft 365", "Hulu", "Max"
        )
        for (k in known) if (hay.contains(k, ignoreCase = true)) return k
        var cleaned = title.trim()
            .replace(Regex("\\b(payment|receipt|invoice|charged|subscription|renewal|purchase)\\b", RegexOption.IGNORE_CASE), "")
            .replace(Regex("\\s+"), " ").trim()
            .trim(':', '-', '|', ' ')
        if (cleaned.length > Validation.MAX_NAME_LEN) cleaned = cleaned.take(Validation.MAX_NAME_LEN)
        return cleaned.takeIf { it.length >= 2 && Validation.validateName(it) == null }
    }

    private fun pickAmount(text: String): AmountPick {
        val re = Regex("""[$€£₹¥]?\s*\d[\d.,]*[.,]\d{2}""")
        val m = re.find(text) ?: return AmountPick(null, null)
        val raw = m.value
        val cleaned = raw.filter { it.isDigit() || it == '.' || it == ',' }
        val minor = amountToMinor(cleaned) ?: return AmountPick(null, raw)
        if (minor > Validation.MAX_COST_MINOR) return AmountPick(null, raw)
        return AmountPick(minor, raw)
    }

    private fun amountToMinor(cleaned: String): Long? {
        val hasDot = '.' in cleaned; val hasComma = ',' in cleaned
        val normalized = if (hasDot && hasComma) {
            val lastSep = maxOf(cleaned.lastIndexOf('.'), cleaned.lastIndexOf(','))
            val decimalChar = cleaned[lastSep]
            val otherChar = if (decimalChar == '.') ',' else '.'
            cleaned.replace(otherChar.toString(), "").replace(decimalChar, '.')
        } else if (hasComma) cleaned.replace(',', '.') else cleaned
        return MoneyUtils.parseToMinor(normalized)
    }

    private fun pickCurrency(rawAmount: String?, text: String): String? {
        val symbolMap = mapOf('$' to "USD", '€' to "EUR", '£' to "GBP", '₹' to "INR", '¥' to "JPY")
        val source = rawAmount ?: text
        for ((sym, code) in symbolMap) if (sym in source) return code
        val iso = listOf("USD", "EUR", "GBP", "INR", "JPY", "AUD", "CAD", "CHF", "CNY", "SGD")
        for (code in iso) if (Regex("\\b$code\\b").containsMatchIn(text)) return code
        return null
    }

    private fun pickDate(text: String): Long? {
        Regex("""(\d{4})-(\d{1,2})-(\d{1,2})""").find(text)?.let { m ->
            runCatching { LocalDate.of(m.groupValues[1].toInt(), m.groupValues[2].toInt(), m.groupValues[3].toInt()) }
                .getOrNull()?.let { return it.toEpochDay() }
        }
        Regex("""(\d{1,2})/(\d{1,2})/(\d{4})""").find(text)?.let { m ->
            val a = m.groupValues[1].toInt(); val b = m.groupValues[2].toInt(); val y = m.groupValues[3].toInt()
            val dayFirst = runCatching { LocalDate.of(y, b, a) }.getOrNull()
            if (dayFirst != null) return dayFirst.toEpochDay()
            val monthFirst = runCatching { LocalDate.of(y, a, b) }.getOrNull()
            if (monthFirst != null) return monthFirst.toEpochDay()
        }
        val patterns = listOf("d MMM yyyy", "MMM d, yyyy")
        for (p in patterns) {
            val fmt = DateTimeFormatter.ofPattern(p, Locale.ENGLISH)
            for (candidate in candidateDateStrings(text)) {
                runCatching { LocalDate.parse(candidate, fmt) }.getOrNull()?.let { return it.toEpochDay() }
            }
        }
        return null
    }

    private fun candidateDateStrings(text: String): List<String> {
        val out = mutableListOf<String>()
        Regex("""\d{1,2}\s+[A-Za-z]{3,9}\s+\d{4}""").findAll(text).forEach { out.add(it.value) }
        Regex("""[A-Za-z]{3,9}\s+\d{1,2},\s+\d{4}""").findAll(text).forEach { out.add(it.value) }
        return out
    }
}
