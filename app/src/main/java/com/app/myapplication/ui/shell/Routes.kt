package com.app.myapplication.ui.shell

import kotlinx.serialization.Serializable

/** Typed navigation destinations. No screen inspects raw route strings. */
@Serializable data object HomeRoute
@Serializable data object InsightsRoute
@Serializable data object CalendarRoute
@Serializable data object SettingsRoute
@Serializable data object SettingsAccountRoute
@Serializable data object SettingsPremiumRoute
@Serializable data object SettingsSecurityRoute
@Serializable data object SettingsAppearanceRoute
@Serializable data object SettingsDefaultsRoute
@Serializable data object SettingsNotificationsRoute
@Serializable data object SettingsBackupRoute
@Serializable data object SettingsAlertsRoute
@Serializable data object SettingsPrivacyRoute
@Serializable data object CancelledRoute
@Serializable data object AddRoute
@Serializable data object SignInRoute
@Serializable data object SignUpRoute
@Serializable data object ForgotRoute
@Serializable data object DraftsRoute
@Serializable data object PaywallRoute
@Serializable data object BillingRoute
@Serializable data class DetailRoute(val id: Long)
@Serializable data class EditRoute(val id: Long)

/** How a destination participates in the wide-screen pane layout. */
enum class PaneBehavior { LIST_DETAIL, DETAIL, FULL_SCREEN }

/**
 * Single source of truth for shell chrome decisions per destination.
 * Keeping this metadata typed avoids route-string sniffing throughout the UI.
 */
data class DestinationSpec(
    val topLevel: Boolean,
    val hidesDock: Boolean,
    val showsAddAction: Boolean,
    val paneBehavior: PaneBehavior
)

fun Any.destinationSpec(): DestinationSpec = when (this) {
    HomeRoute -> DestinationSpec(
        topLevel = true,
        hidesDock = false,
        showsAddAction = true,
        paneBehavior = PaneBehavior.LIST_DETAIL
    )
    InsightsRoute, CalendarRoute -> DestinationSpec(
        topLevel = true,
        hidesDock = false,
        showsAddAction = false,
        paneBehavior = PaneBehavior.LIST_DETAIL
    )
    // Mock chrome: Settings sub-screens keep the dock with Settings active; Drafts and
    // Cancelled keep the dock with no active tab.
    SettingsRoute, SettingsAccountRoute, SettingsPremiumRoute, SettingsSecurityRoute,
    SettingsAppearanceRoute, SettingsDefaultsRoute, SettingsNotificationsRoute,
    SettingsBackupRoute, SettingsAlertsRoute, SettingsPrivacyRoute, DraftsRoute, CancelledRoute ->
        DestinationSpec(
            topLevel = true,
            hidesDock = false,
            showsAddAction = false,
            paneBehavior = PaneBehavior.FULL_SCREEN
        )
    is DetailRoute -> DestinationSpec(
        topLevel = false,
        hidesDock = true,
        showsAddAction = false,
        paneBehavior = PaneBehavior.DETAIL
    )
    is EditRoute, AddRoute -> DestinationSpec(
        topLevel = false,
        hidesDock = true,
        showsAddAction = false,
        paneBehavior = PaneBehavior.FULL_SCREEN
    )
    SignInRoute, SignUpRoute, ForgotRoute, PaywallRoute, BillingRoute ->
        DestinationSpec(
            topLevel = false,
            hidesDock = true,
            showsAddAction = false,
            paneBehavior = PaneBehavior.FULL_SCREEN
        )
    else -> DestinationSpec(
        topLevel = false,
        hidesDock = true,
        showsAddAction = false,
        paneBehavior = PaneBehavior.FULL_SCREEN
    )
}
