package com.app.myapplication.ui

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.app.myapplication.R
import com.app.myapplication.domain.Validation

/** Maps stable domain validation keys to localized UI copy. */
object ValidationMessages {
    fun keyFor(message: String?): String? = when {
        message == null -> null
        message.startsWith(Validation.KEY_CURRENCY_UNKNOWN_PREFIX) -> "currency_unknown"
        else -> when (message) {
            Validation.KEY_NAME_REQUIRED -> "name_required"
            Validation.KEY_NAME_TOO_LONG -> "name_too_long"
            Validation.KEY_NAME_INVALID -> "name_invalid"
            Validation.KEY_NOTES_TOO_LONG -> "notes_too_long"
            Validation.KEY_NOTES_INVALID -> "notes_invalid"
            Validation.KEY_COST_NEGATIVE -> "cost_negative"
            Validation.KEY_COST_TOO_LARGE -> "cost_too_large"
            Validation.KEY_AMOUNT_INVALID -> "amount_invalid"
            Validation.KEY_CURRENCY_FORMAT -> "currency_format"
            Validation.KEY_LEAD_RANGE -> "lead_range"
            Validation.KEY_CUSTOM_RANGE -> "custom_range"
            Validation.KEY_EMAIL_REQUIRED -> "email_required"
            Validation.KEY_EMAIL_INVALID -> "email_invalid"
            Validation.KEY_PASSWORD_SHORT -> "password_short"
            Validation.KEY_PASSWORD_LONG -> "password_long"
            Validation.KEY_PASSWORD_INVALID -> "password_invalid"
            Validation.KEY_PASSWORD_MISMATCH -> "password_mismatch"
            else -> null
        }
    }

    fun localizeKey(message: String?, context: Context): String? {
        if (message == null) return null
        return when (keyFor(message)) {
            "name_required" -> context.getString(R.string.val_name_required)
            "name_too_long" -> context.getString(R.string.val_name_too_long, Validation.MAX_NAME_LEN)
            "name_invalid" -> context.getString(R.string.val_name_invalid)
            "notes_too_long" -> context.getString(R.string.val_notes_too_long, Validation.MAX_NOTES_LEN)
            "notes_invalid" -> context.getString(R.string.val_notes_invalid)
            "cost_negative" -> context.getString(R.string.val_cost_negative)
            "cost_too_large" -> context.getString(R.string.val_cost_too_large)
            "amount_invalid" -> context.getString(R.string.val_amount_invalid)
            "currency_format" -> context.getString(R.string.val_currency_format)
            "currency_unknown" -> context.getString(R.string.val_currency_unknown, message.removePrefix(Validation.KEY_CURRENCY_UNKNOWN_PREFIX))
            "lead_range" -> context.getString(R.string.val_lead_range, Validation.MIN_REMINDER_LEAD_DAYS, Validation.MAX_REMINDER_LEAD_DAYS)
            "custom_range" -> context.getString(R.string.val_custom_range, Validation.MIN_CUSTOM_DAYS, Validation.MAX_CUSTOM_DAYS)
            "email_required" -> context.getString(R.string.val_email_required)
            "email_invalid" -> context.getString(R.string.val_email_invalid)
            "password_short" -> context.getString(R.string.val_password_short, Validation.MIN_PASSWORD_LEN)
            "password_long" -> context.getString(R.string.val_password_long, Validation.MAX_PASSWORD_LEN)
            "password_invalid" -> context.getString(R.string.val_password_invalid)
            "password_mismatch" -> context.getString(R.string.val_password_mismatch)
            else -> message
        }
    }
}

@Composable
fun localizedValidationMessage(message: String?): String? {
    if (message == null) return null
    return when (ValidationMessages.keyFor(message)) {
        "name_required" -> stringResource(R.string.val_name_required)
        "name_too_long" -> stringResource(R.string.val_name_too_long, Validation.MAX_NAME_LEN)
        "name_invalid" -> stringResource(R.string.val_name_invalid)
        "notes_too_long" -> stringResource(R.string.val_notes_too_long, Validation.MAX_NOTES_LEN)
        "notes_invalid" -> stringResource(R.string.val_notes_invalid)
        "cost_negative" -> stringResource(R.string.val_cost_negative)
        "cost_too_large" -> stringResource(R.string.val_cost_too_large)
        "amount_invalid" -> stringResource(R.string.val_amount_invalid)
        "currency_format" -> stringResource(R.string.val_currency_format)
        "currency_unknown" -> stringResource(R.string.val_currency_unknown, message.removePrefix(Validation.KEY_CURRENCY_UNKNOWN_PREFIX))
        "lead_range" -> stringResource(R.string.val_lead_range, Validation.MIN_REMINDER_LEAD_DAYS, Validation.MAX_REMINDER_LEAD_DAYS)
        "custom_range" -> stringResource(R.string.val_custom_range, Validation.MIN_CUSTOM_DAYS, Validation.MAX_CUSTOM_DAYS)
        "email_required" -> stringResource(R.string.val_email_required)
        "email_invalid" -> stringResource(R.string.val_email_invalid)
        "password_short" -> stringResource(R.string.val_password_short, Validation.MIN_PASSWORD_LEN)
        "password_long" -> stringResource(R.string.val_password_long, Validation.MAX_PASSWORD_LEN)
        "password_invalid" -> stringResource(R.string.val_password_invalid)
        "password_mismatch" -> stringResource(R.string.val_password_mismatch)
        else -> message
    }
}
