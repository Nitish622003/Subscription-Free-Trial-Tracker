package com.app.myapplication.domain

import java.text.NumberFormat
import java.util.Currency
import java.util.Locale

object MoneyUtils {

    /** Parse user-entered decimal text (e.g. "12.99") to minor units. Null if invalid/negative. */
    fun parseToMinor(text: String): Long? {
        val t = text.trim().replace(",", ".")
        if (t.isEmpty()) return null
        val parts = t.split(".")
        if (parts.size > 2) return null
        val wholeText = parts[0].removePrefix("+")
        if (wholeText.startsWith("-")) return null
        val whole = wholeText.toLongOrNull() ?: return null
        if (whole.toString() != wholeText.trimStart('0').ifEmpty { "0" } && wholeText.length > 1 && wholeText.startsWith("0")) {
            // still numeric; fall through
        }
        val fracText = if (parts.size == 2) parts[1] else ""
        if (!fracText.all { it.isDigit() }) return null
        if (fracText.length > 2) return null
        val frac = when (fracText.length) {
            0 -> 0L
            1 -> (fracText.toLong()) * 10L
            else -> fracText.toLong()
        }
        return whole * 100L + frac
    }

    /** Minor units back to editable decimal text, e.g. 1299 -> "12.99", 1200 -> "12.00". */
    fun minorToText(minor: Long): String {
        val whole = minor / 100L
        val frac = (minor % 100L).toString().padStart(2, '0')
        return "$whole.$frac"
    }

    fun format(minor: Long, currencyCode: String, locale: Locale = Locale.getDefault()): String {
        val fmt = NumberFormat.getCurrencyInstance(locale)
        return try {
            fmt.currency = Currency.getInstance(currencyCode)
            fmt.format(minor / 100.0)
        } catch (e: Exception) {
            "$currencyCode ${(minor / 100.0)}"
        }
    }


    fun defaultCurrencyCode(locale: Locale = Locale.getDefault()): String =
        runCatching { Currency.getInstance(locale).currencyCode }
            .getOrElse { "USD" }
}
