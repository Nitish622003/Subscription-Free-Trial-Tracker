package com.app.myapplication.domain

/**
 * Pure-Kotlin input validation for v1.1. No Android dependencies so every rule is JVM-testable.
 * Each `validate*` returns a user-facing error string, or null when the value is acceptable.
 * `clean*` helpers return the value that should actually be stored.
 */
object Validation {
    const val MAX_NAME_LEN = 60
    const val MAX_NOTES_LEN = 500
    const val MAX_COST_MINOR = 999_999_999L // 9,999,999.99 in major units
    const val MIN_PASSWORD_LEN = 8
    const val MAX_PASSWORD_LEN = 128
    const val MAX_EMAIL_LEN = 254
    const val MIN_REMINDER_LEAD_DAYS = 0
    const val MAX_REMINDER_LEAD_DAYS = 30
    const val MIN_CUSTOM_DAYS = 1
    const val MAX_CUSTOM_DAYS = 3650
    const val KEY_NAME_REQUIRED = "val:name_required"
    const val KEY_NAME_TOO_LONG = "val:name_too_long"
    const val KEY_NAME_INVALID = "val:name_invalid"
    const val KEY_NOTES_TOO_LONG = "val:notes_too_long"
    const val KEY_NOTES_INVALID = "val:notes_invalid"
    const val KEY_COST_NEGATIVE = "val:cost_negative"
    const val KEY_COST_TOO_LARGE = "val:cost_too_large"
    const val KEY_AMOUNT_INVALID = "val:amount_invalid"
    const val KEY_CURRENCY_FORMAT = "val:currency_format"
    const val KEY_CURRENCY_UNKNOWN = "val:currency_unknown"
    const val KEY_CURRENCY_UNKNOWN_PREFIX = "val:currency_unknown:"
    const val KEY_LEAD_RANGE = "val:lead_range"
    const val KEY_CUSTOM_RANGE = "val:custom_range"
    const val KEY_EMAIL_REQUIRED = "val:email_required"
    const val KEY_EMAIL_INVALID = "val:email_invalid"
    const val KEY_PASSWORD_SHORT = "val:password_short"
    const val KEY_PASSWORD_LONG = "val:password_long"
    const val KEY_PASSWORD_INVALID = "val:password_invalid"
    const val KEY_PASSWORD_MISMATCH = "val:password_mismatch" 

    fun validateName(raw: String): String? {
        val t = raw.trim()
        if (t.isEmpty()) return KEY_NAME_REQUIRED
        if (t.length > MAX_NAME_LEN) return KEY_NAME_TOO_LONG
        if (t.any { it.isISOControl() }) return KEY_NAME_INVALID
        return null
    }

    fun cleanName(raw: String): String = raw.trim()

    fun validateNotes(raw: String?): String? {
        if (raw == null) return null
        if (raw.length > MAX_NOTES_LEN) return KEY_NOTES_TOO_LONG
        if (raw.any { it.isISOControl() && it != '\n' && it != '\t' }) return KEY_NOTES_INVALID
        return null
    }

    fun cleanNotes(raw: String?): String? =
        raw?.trim()?.takeIf { it.isNotEmpty() }

    /** Cost is optional in the model (0 = free/unknown), so negatives and over-max are errors. */
    fun validateCostMinor(costMinor: Long): String? = when {
        costMinor < 0L -> KEY_COST_NEGATIVE
        costMinor > MAX_COST_MINOR -> KEY_COST_TOO_LARGE
        else -> null
    }

    fun validateCostText(raw: String): String? {
        val t = raw.trim()
        if (t.isEmpty()) return null // empty means 0 / not set
        val minor = MoneyUtils.parseToMinor(t) ?: return KEY_AMOUNT_INVALID
        return validateCostMinor(minor)
    }

    fun validateCurrencyCode(raw: String): String? {
        val t = raw.trim().uppercase()
        if (t.length != 3 || !t.all { it in 'A'..'Z' }) return KEY_CURRENCY_FORMAT
        return runCatching { java.util.Currency.getInstance(t) }
            .fold(onSuccess = { null }, onFailure = { KEY_CURRENCY_UNKNOWN_PREFIX + t })
    }

    fun cleanCurrencyCode(raw: String): String = raw.trim().uppercase()

    fun validateReminderLeadDays(days: Int): String? =
        if (days in MIN_REMINDER_LEAD_DAYS..MAX_REMINDER_LEAD_DAYS) null
        else KEY_LEAD_RANGE

    fun validateCustomDays(days: Int?): String? {
        if (days == null) return null
        return if (days in MIN_CUSTOM_DAYS..MAX_CUSTOM_DAYS) null
        else KEY_CUSTOM_RANGE
    }

    fun validateEmail(raw: String): String? {
        val t = raw.trim().lowercase()
        if (t.isEmpty()) return KEY_EMAIL_REQUIRED
        if (t.length > MAX_EMAIL_LEN) return KEY_EMAIL_INVALID
        if (t.any { it.isWhitespace() || it.isISOControl() }) return KEY_EMAIL_INVALID
        val at = t.indexOf('@')
        if (at <= 0 || at != t.lastIndexOf('@')) return KEY_EMAIL_INVALID
        val local = t.substring(0, at)
        val domain = t.substring(at + 1)
        if (local.length > 64) return KEY_EMAIL_INVALID
        if (domain.isEmpty() || !domain.contains('.')) return KEY_EMAIL_INVALID
        if (domain.startsWith('.') || domain.endsWith('.') || domain.contains("..")) return KEY_EMAIL_INVALID
        if (domain.substringAfterLast('.').length < 2) return KEY_EMAIL_INVALID
        if (!t.all { it.isLetterOrDigit() || it in "@._%+-" }) return KEY_EMAIL_INVALID
        return null
    }

    fun cleanEmail(raw: String): String = raw.trim().lowercase()

    fun validatePassword(raw: String): String? = when {
        raw.length < MIN_PASSWORD_LEN -> KEY_PASSWORD_SHORT
        raw.length > MAX_PASSWORD_LEN -> KEY_PASSWORD_LONG
        raw.any { it.isISOControl() } -> KEY_PASSWORD_INVALID
        else -> null
    }

    fun validatePasswordConfirmation(password: String, confirmation: String): String? =
        if (password == confirmation) null else KEY_PASSWORD_MISMATCH

    fun containsControlChars(raw: String): Boolean = raw.any { it.isISOControl() }
}
