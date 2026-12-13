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

    fun validateName(raw: String): String? {
        val t = raw.trim()
        if (t.isEmpty()) return "Name is required"
        if (t.length > MAX_NAME_LEN) return "Name must be at most $MAX_NAME_LEN characters"
        if (t.any { it.isISOControl() }) return "Name contains invalid characters"
        return null
    }

    fun cleanName(raw: String): String = raw.trim()

    fun validateNotes(raw: String?): String? {
        if (raw == null) return null
        if (raw.length > MAX_NOTES_LEN) return "Notes must be at most $MAX_NOTES_LEN characters"
        if (raw.any { it.isISOControl() && it != '\n' && it != '\t' }) return "Notes contain invalid characters"
        return null
    }

    fun cleanNotes(raw: String?): String? =
        raw?.trim()?.takeIf { it.isNotEmpty() }

    /** Cost is optional in the model (0 = free/unknown), so negatives and over-max are errors. */
    fun validateCostMinor(costMinor: Long): String? = when {
        costMinor < 0L -> "Cost cannot be negative"
        costMinor > MAX_COST_MINOR -> "Cost is too large"
        else -> null
    }

    fun validateCostText(raw: String): String? {
        val t = raw.trim()
        if (t.isEmpty()) return null // empty means 0 / not set
        val minor = MoneyUtils.parseToMinor(t) ?: return "Enter a valid amount, e.g. 12.99"
        return validateCostMinor(minor)
    }

    fun validateCurrencyCode(raw: String): String? {
        val t = raw.trim().uppercase()
        if (t.length != 3 || !t.all { it in 'A'..'Z' }) return "Choose a 3-letter currency code, e.g. USD"
        return runCatching { java.util.Currency.getInstance(t) }
            .fold(onSuccess = { null }, onFailure = { "Unknown currency code: $t" })
    }

    fun cleanCurrencyCode(raw: String): String = raw.trim().uppercase()

    fun validateReminderLeadDays(days: Int): String? =
        if (days in MIN_REMINDER_LEAD_DAYS..MAX_REMINDER_LEAD_DAYS) null
        else "Reminder must be between $MIN_REMINDER_LEAD_DAYS and $MAX_REMINDER_LEAD_DAYS days before"

    fun validateCustomDays(days: Int?): String? {
        if (days == null) return null
        return if (days in MIN_CUSTOM_DAYS..MAX_CUSTOM_DAYS) null
        else "Custom period must be between $MIN_CUSTOM_DAYS and $MAX_CUSTOM_DAYS days"
    }

    fun validateEmail(raw: String): String? {
        val t = raw.trim().lowercase()
        if (t.isEmpty()) return "Email is required"
        if (t.length > MAX_EMAIL_LEN) return "Email is too long"
        if (t.any { it.isWhitespace() || it.isISOControl() }) return "Enter a valid email address"
        val at = t.indexOf('@')
        if (at <= 0 || at != t.lastIndexOf('@')) return "Enter a valid email address"
        val local = t.substring(0, at)
        val domain = t.substring(at + 1)
        if (local.length > 64) return "Enter a valid email address"
        if (domain.isEmpty() || !domain.contains('.')) return "Enter a valid email address"
        if (domain.startsWith('.') || domain.endsWith('.') || domain.contains("..")) return "Enter a valid email address"
        if (domain.substringAfterLast('.').length < 2) return "Enter a valid email address"
        if (!t.all { it.isLetterOrDigit() || it in "@._%+-" }) return "Enter a valid email address"
        return null
    }

    fun cleanEmail(raw: String): String = raw.trim().lowercase()

    fun validatePassword(raw: String): String? = when {
        raw.length < MIN_PASSWORD_LEN -> "Password must be at least $MIN_PASSWORD_LEN characters"
        raw.length > MAX_PASSWORD_LEN -> "Password must be at most $MAX_PASSWORD_LEN characters"
        raw.any { it.isISOControl() } -> "Password contains invalid characters"
        else -> null
    }

    fun validatePasswordConfirmation(password: String, confirmation: String): String? =
        if (password == confirmation) null else "Passwords do not match"

    fun containsControlChars(raw: String): Boolean = raw.any { it.isISOControl() }
}
