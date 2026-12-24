package com.app.myapplication.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.app.myapplication.R
import com.app.myapplication.auth.AuthErrorCodes
import com.app.myapplication.premium.BillingEvent

/**
 * One-shot user feedback emitted by [AppViewModel]. The UI resolves it to localized
 * copy so the ViewModel never holds raw English UI strings.
 */
sealed interface UiMessage {
    data class Added(val name: String) : UiMessage
    data object Saved : UiMessage
    data object FreeLimit : UiMessage
    data class Duplicated(val name: String) : UiMessage
    data class ImportComplete(val count: Int, val skipped: Int) : UiMessage
    data object ImportFailed : UiMessage
    data object ExcelExported : UiMessage
    data object ExportFailed : UiMessage
    data object TemplateSaved : UiMessage
    data object TemplateDeleted : UiMessage
}

/** Pure key mapping so unit tests can verify every variant resolves to a resource. */
fun uiMessageStringRes(message: UiMessage): Int = when (message) {
    is UiMessage.Added -> R.string.msg_added
    UiMessage.Saved -> R.string.saved_message
    UiMessage.FreeLimit -> R.string.free_limit_reached
    is UiMessage.Duplicated -> R.string.msg_duplicated
    is UiMessage.ImportComplete ->
        if (message.skipped > 0) R.string.msg_import_complete_skipped else R.string.msg_import_complete
    UiMessage.ImportFailed -> R.string.msg_import_failed_generic
    UiMessage.ExcelExported -> R.string.msg_excel_exported
    UiMessage.ExportFailed -> R.string.status_export_failed
    UiMessage.TemplateSaved -> R.string.msg_template_saved
    UiMessage.TemplateDeleted -> R.string.msg_template_deleted
}

object UiTextKeys {
    const val SAVED = "saved"

    /**
     * Maps a typed auth failure code (or legacy/demo typed key) to a localized string
     * resource. Never inspects raw English substrings; unknown codes resolve to generic.
     * `val:` validation keys are routed through [ValidationMessages] instead.
     */
    fun authFailureRes(message: String?): Int? {
        if (message == null) return null
        if (ValidationMessages.keyFor(message) != null) return null
        return when (message) {
            AuthErrorCodes.CREDENTIALS -> R.string.auth_err_credentials
            AuthErrorCodes.EXISTS -> R.string.auth_err_exists
            AuthErrorCodes.NO_ACCOUNT -> R.string.auth_err_no_account
            AuthErrorCodes.GOOGLE_UNCONFIGURED -> R.string.auth_err_google_unconfigured
            AuthErrorCodes.NOT_CONFIGURED -> R.string.auth_err_not_configured
            AuthErrorCodes.GOOGLE_INTERRUPTED -> R.string.auth_err_google_interrupted
            AuthErrorCodes.GOOGLE_FAILED -> R.string.auth_err_google_failed
            AuthErrorCodes.WEAK_PASSWORD -> R.string.auth_err_weak_password
            AuthErrorCodes.NETWORK -> R.string.auth_err_network
            AuthErrorCodes.TOO_MANY_ATTEMPTS -> R.string.auth_err_too_many_attempts
            AuthErrorCodes.BIOMETRIC_FAILED -> R.string.auth_err_biometric
            else -> R.string.auth_err_generic
        }
    }

    fun billingEventRes(event: BillingEvent): Int = when (event) {
        BillingEvent.PurchaseActivated -> R.string.billing_event_activated
        BillingEvent.PurchaseCancelled -> R.string.billing_event_cancelled
        is BillingEvent.PurchaseFailed -> R.string.billing_event_purchase_failed
        BillingEvent.RestoreSuccess -> R.string.billing_event_restore_success
        BillingEvent.RestoreNone -> R.string.billing_event_restore_none
        BillingEvent.RestoreFailed -> R.string.billing_event_restore_failed
        BillingEvent.NotReady -> R.string.billing_event_not_ready
        BillingEvent.PlanUnavailable -> R.string.billing_event_plan_unavailable
        is BillingEvent.LaunchFailed -> R.string.billing_event_launch_failed
        BillingEvent.Disconnected -> R.string.billing_event_disconnected
    }
}

@Composable
fun UiMessage.localized(): String = when (this) {
    is UiMessage.Added -> stringResource(R.string.msg_added, name)
    UiMessage.Saved -> stringResource(R.string.saved_message)
    UiMessage.FreeLimit -> stringResource(R.string.free_limit_reached)
    is UiMessage.Duplicated -> stringResource(R.string.msg_duplicated, name)
    is UiMessage.ImportComplete ->
        if (skipped > 0) stringResource(R.string.msg_import_complete_skipped, count, skipped)
        else stringResource(R.string.msg_import_complete, count)
    UiMessage.ImportFailed -> stringResource(R.string.msg_import_failed_generic)
    UiMessage.ExcelExported -> stringResource(R.string.msg_excel_exported)
    UiMessage.ExportFailed -> stringResource(R.string.status_export_failed)
    UiMessage.TemplateSaved -> stringResource(R.string.msg_template_saved)
    UiMessage.TemplateDeleted -> stringResource(R.string.msg_template_deleted)
}

/**
 * Resolves auth failures: `val:` domain keys route through [ValidationMessages]; typed
 * auth codes map onto localized auth errors. Never returns the raw repository text.
 */
@Composable
fun localizedAuthError(message: String?): String? {
    if (message == null) return null
    val validation = localizedValidationMessage(message)
    val res = UiTextKeys.authFailureRes(message)
    return when {
        res != null -> stringResource(res)
        ValidationMessages.keyFor(message) != null -> validation
        else -> stringResource(R.string.auth_err_generic)
    }
}

@Composable
fun localizedBillingEvent(event: BillingEvent): String = when (event) {
    is BillingEvent.PurchaseFailed -> stringResource(R.string.billing_event_purchase_failed, event.code)
    is BillingEvent.LaunchFailed -> stringResource(R.string.billing_event_launch_failed, event.code)
    else -> stringResource(UiTextKeys.billingEventRes(event))
}
